package edu.psut.se.gp11.library.reservation;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import edu.psut.se.gp11.library.catalog.BookCopy;
import edu.psut.se.gp11.library.catalog.Title;
import edu.psut.se.gp11.library.member.Member;

/** A member waits for a title (FR-22), then one copy is held for them (FR-23). See uml/state-reservation.puml. */
@Entity
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "title_id")
    private Title title;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member member;

    /** Empty while the member is waiting. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "held_copy_id")
    private BookCopy heldCopy;

    @Enumerated(EnumType.STRING)
    private ReservationStatus status;

    /** Gives the place in the queue. */
    private LocalDateTime createdAt;

    private LocalDateTime readyAt;

    private LocalDateTime holdExpiresAt;

    protected Reservation() {
        // required by JPA
    }

    public Reservation(Title title, Member member, LocalDateTime createdAt) {
        this.title = title;
        this.member = member;
        this.createdAt = createdAt;
        this.status = ReservationStatus.WAITING;
    }

    /** FR-23 */
    public void makeReady(BookCopy copy, LocalDateTime now, LocalDateTime holdExpiresAt) {
        requireStatus(ReservationStatus.WAITING);
        this.status = ReservationStatus.READY;
        this.heldCopy = copy;
        this.readyAt = now;
        this.holdExpiresAt = holdExpiresAt;
    }

    /** FR-26 */
    public void fulfil() {
        requireStatus(ReservationStatus.READY);
        status = ReservationStatus.FULFILLED;
    }

    /** FR-24 */
    public void expire() {
        requireStatus(ReservationStatus.READY);
        status = ReservationStatus.EXPIRED;
    }

    /** FR-25 */
    public void cancel() {
        if (!isActive()) {
            throw new ReservationRuleException("This reservation is already closed");
        }
        status = ReservationStatus.CANCELLED;
    }

    private void requireStatus(ReservationStatus required) {
        if (status != required) {
            throw new ReservationRuleException("This reservation is " + status);
        }
    }

    public boolean isActive() {
        return status == ReservationStatus.WAITING || isReady();
    }

    public boolean isReady() {
        return status == ReservationStatus.READY;
    }

    public boolean isHoldExpired(LocalDateTime now) {
        return isReady() && !now.isBefore(holdExpiresAt);
    }

    public Long getId() {
        return id;
    }

    public Title getTitle() {
        return title;
    }

    public Member getMember() {
        return member;
    }

    public BookCopy getHeldCopy() {
        return heldCopy;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getReadyAt() {
        return readyAt;
    }

    public LocalDateTime getHoldExpiresAt() {
        return holdExpiresAt;
    }
}
