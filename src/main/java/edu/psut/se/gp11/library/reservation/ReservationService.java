package edu.psut.se.gp11.library.reservation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.catalog.BookCopy;
import edu.psut.se.gp11.library.catalog.CatalogService;
import edu.psut.se.gp11.library.catalog.Title;
import edu.psut.se.gp11.library.config.LendingPolicy;
import edu.psut.se.gp11.library.config.LendingPolicyService;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.member.MemberService;

/**
 * Reservation use cases (FR-22 to FR-26). Everybody who changes the queue of a title locks the title first, so the
 * changes happen one after the other (NFR-03). The order of locks is always: member, title, copy.
 */
@Service
@Transactional(readOnly = true)
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final MemberService memberService;
    private final CatalogService catalogService;
    private final LendingPolicyService lendingPolicyService;

    public ReservationService(ReservationRepository reservationRepository, MemberService memberService,
            CatalogService catalogService, LendingPolicyService lendingPolicyService) {
        this.reservationRepository = reservationRepository;
        this.memberService = memberService;
        this.catalogService = catalogService;
        this.lendingPolicyService = lendingPolicyService;
    }

    /** FR-22, see uml/seq-reservation.puml */
    @Transactional
    public Reservation reserve(Long titleId, Long accountId) {
        Member member = memberService.lockMemberByAccount(accountId);
        memberService.requireEligible(member, LocalDate.now()); // BR-07
        Title title = catalogService.lockTitle(titleId);
        requireMayReserve(member, title);
        return reservationRepository.save(new Reservation(title, member, LocalDateTime.now()));
    }

    /** BR-09 */
    private void requireMayReserve(Member member, Title title) {
        if (!title.isActive()) {
            throw new ReservationRuleException("This title is deactivated");
        }
        if (reservationRepository.hasActive(member.getId(), title.getId())) {
            throw new ReservationRuleException("You have already reserved this title");
        }
        if (reservationRepository.hasTitleOnLoan(member.getId(), title.getId())) {
            throw new ReservationRuleException("You have this title on loan");
        }
        if (catalogService.hasAvailableCopy(title.getId())) {
            throw new ReservationRuleException("A copy of this title is available, so it cannot be reserved");
        }
        int limit = lendingPolicyService.getPolicy().getMaxActiveReservations();
        if (reservationRepository.countActive(member.getId()) >= limit) {
            throw new ReservationRuleException("You already have " + limit + " active reservations");
        }
    }

    /**
     * FR-23: gives an available copy to the first member in the queue. When nobody is waiting, it stays AVAILABLE.
     * MANDATORY: the caller has locked the title and the copy, see CatalogService.lockTitle().
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void holdForNext(BookCopy copy) {
        reservationRepository.findFirstByTitleIdAndStatusOrderByCreatedAtAscIdAsc(
                copy.getTitle().getId(), ReservationStatus.WAITING).ifPresent(next -> {
                    LendingPolicy policy = lendingPolicyService.getPolicy();
                    LocalDateTime now = LocalDateTime.now();
                    copy.hold();
                    next.makeReady(copy, now, now.plusDays(policy.getHoldPeriodDays())); // BR-06
                });
    }

    /**
     * FR-26, see uml/seq-reservation-checkout.puml. Afterwards the copy is AVAILABLE, and the checkout that called
     * this lends it in the same transaction.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void collect(BookCopy copy, Member member) {
        Reservation reservation = reservationRepository.findReadyByCopy(copy.getId())
                .filter(ready -> ready.getMember().getId().equals(member.getId()))
                .orElseThrow(() -> new ReservationRuleException("Copy is on hold for another member"));
        reservation.fulfil();
        copy.releaseHold();
    }

    /** FR-25 and NFR-01: a member may cancel only their own reservation. A held copy goes to the next member. */
    @Transactional
    public Reservation cancelOwn(Long reservationId, Long accountId) {
        Reservation reservation = lockReservation(reservationId);
        if (!reservation.getMember().getUserAccount().getId().equals(accountId)) {
            throw new AccessDeniedException("Not your reservation");
        }
        boolean wasReady = reservation.isReady();
        reservation.cancel();
        if (wasReady) {
            passOn(reservation.getHeldCopy());
        }
        return reservation;
    }

    public List<Long> findExpiredHolds() {
        return reservationRepository.findExpiredHolds(LocalDateTime.now());
    }

    /**
     * FR-24, see uml/seq-hold-expiry.puml.
     *
     * @return false when the copy was collected or the reservation cancelled in the meantime
     */
    @Transactional
    public boolean expireHold(Long reservationId) {
        Reservation reservation = lockReservation(reservationId);
        if (!reservation.isHoldExpired(LocalDateTime.now())) {
            return false;
        }
        reservation.expire();
        passOn(reservation.getHeldCopy());
        return true;
    }

    private void passOn(BookCopy copy) {
        copy.releaseHold();
        holdForNext(copy);
    }

    /** Locks the title and, for a READY reservation, its copy. Only then is the reservation read. */
    private Reservation lockReservation(Long reservationId) {
        Long titleId = reservationRepository.findTitleId(reservationId)
                .orElseThrow(ReservationNotFoundException::new);
        catalogService.lockTitle(titleId);
        reservationRepository.findHeldBarcode(reservationId).ifPresent(catalogService::lockCopy);
        return reservationRepository.findById(reservationId).orElseThrow(ReservationNotFoundException::new);
    }

    /** BR-03: a loan cannot be renewed while another member is waiting for the title. */
    public boolean isAwaitedByOthers(Long titleId, Long memberId) {
        return reservationRepository.existsByTitleIdAndStatusAndMemberIdNot(
                titleId, ReservationStatus.WAITING, memberId);
    }

    /** For the message at the return desk (FR-23). */
    public Optional<Reservation> getHoldOfCopy(Long copyId) {
        return reservationRepository.findReadyByCopy(copyId);
    }

    /** FR-25: the active reservations of the member who is logged in, the oldest first. */
    public List<QueuedReservation> getOwnReservations(Long accountId) {
        return reservationRepository.findActiveOfAccount(accountId).stream()
                .map(reservation -> new QueuedReservation(reservation, positionOf(reservation)))
                .toList();
    }

    private int positionOf(Reservation reservation) {
        return reservation.isReady() ? 0 : 1 + reservationRepository.countWaitingBefore(
                reservation.getTitle().getId(), reservation.getCreatedAt(), reservation.getId());
    }
}
