package edu.psut.se.gp11.library.circulation;

import java.time.LocalDate;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.catalog.BookCopy;
import edu.psut.se.gp11.library.catalog.CatalogService;
import edu.psut.se.gp11.library.config.LendingPolicy;
import edu.psut.se.gp11.library.config.LendingPolicyService;
import edu.psut.se.gp11.library.fine.FineService;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.member.MemberService;
import edu.psut.se.gp11.library.reservation.ReservationService;
import edu.psut.se.gp11.library.security.UserAccount;
import edu.psut.se.gp11.library.security.UserAccountService;

/** Borrowing, return, overdue and renewal use cases UC-11 and UC-13 to UC-19 (FR-13 to FR-21). */
@Service
@Transactional(readOnly = true)
public class LoanService {

    private final LoanRepository loanRepository;
    private final EligibilityService eligibilityService;
    private final MemberService memberService;
    private final CatalogService catalogService;
    private final LendingPolicyService lendingPolicyService;
    private final UserAccountService userAccountService;
    private final FineService fineService;
    private final ReservationService reservationService;

    public LoanService(LoanRepository loanRepository, EligibilityService eligibilityService,
            MemberService memberService, CatalogService catalogService, LendingPolicyService lendingPolicyService,
            UserAccountService userAccountService, FineService fineService,
            ReservationService reservationService) {
        this.loanRepository = loanRepository;
        this.eligibilityService = eligibilityService;
        this.memberService = memberService;
        this.catalogService = catalogService;
        this.lendingPolicyService = lendingPolicyService;
        this.userAccountService = userAccountService;
        this.fineService = fineService;
        this.reservationService = reservationService;
    }

    /**
     * FR-13 and FR-14, see uml/seq-checkout.puml. The member and the copy stay locked until this method ends, so a
     * second checkout waits and then sees the new loan (NFR-03). Always lock the member first and the copy second:
     * with a different order, two checkouts could wait for each other forever.
     */
    @Transactional
    public Loan checkOut(String memberNumber, String barcode, Long librarianId) {
        LocalDate today = LocalDate.now();
        Member member = memberService.lockMember(memberNumber);
        LendingPolicy policy = lendingPolicyService.getPolicy();
        eligibilityService.requireMayBorrow(member, policy, today);

        BookCopy copy = catalogService.lockCopy(barcode);
        if (copy.isOnHold()) {
            reservationService.collect(copy, member); // FR-26
        }
        copy.checkOut();

        UserAccount librarian = userAccountService.getAccount(librarianId);
        try {
            return loanRepository.saveAndFlush(
                    new Loan(copy, member, today, policy.dueDateFrom(today), librarian));
        } catch (DataIntegrityViolationException e) {
            // Second protection: the index uq_loan_active_copy refuses another active loan of the same copy.
            throw new LoanRuleException("Copy is not available for loan");
        }
    }

    /** FR-21: the librarian may renew any member's loan. */
    @Transactional
    public Loan renewLoan(Long loanId, Long librarianId) {
        return renew(loanId, findRenewalTarget(loanId), librarianId);
    }

    /** FR-21 and NFR-01: a member may renew only their own loan. */
    @Transactional
    public Loan renewOwnLoan(Long loanId, Long accountId) {
        RenewalTarget target = findRenewalTarget(loanId);
        if (!target.accountId().equals(accountId)) {
            throw new AccessDeniedException("Not your loan");
        }
        return renew(loanId, target, accountId);
    }

    private RenewalTarget findRenewalTarget(Long loanId) {
        return loanRepository.findRenewalTarget(loanId).orElseThrow(LoanNotFoundException::new);
    }

    /**
     * See uml/seq-renew.puml. The member is locked first and the copy second, as in checkOut(), so two renewals cannot
     * both use the last one, and a return of the same copy waits (NFR-03). The loan is read after the locks.
     */
    private Loan renew(Long loanId, RenewalTarget target, Long accountId) {
        LocalDate today = LocalDate.now();
        Member member = memberService.lockMember(target.memberNumber());
        catalogService.lockCopy(target.barcode());
        Loan loan = loanRepository.findById(loanId).orElseThrow(LoanNotFoundException::new);
        if (!loan.isActive()) {
            throw new LoanRuleException("Only an active or overdue loan can be renewed");
        }
        if (reservationService.isAwaitedByOthers(loan.getCopy().getTitle().getId(), member.getId())) { // BR-03
            throw new LoanRuleException("Another member is waiting for this title");
        }
        LendingPolicy policy = lendingPolicyService.getPolicy();
        eligibilityService.requireMayRenew(member, policy, today);
        loan.renew(policy, today, userAccountService.getAccount(accountId));
        return loan;
    }

    /**
     * FR-17, see uml/seq-return.puml. The member's rules are not checked: a suspended member must be able to return.
     * The locked copy makes a second return at the same moment wait, and then find no active loan (NFR-03).
     */
    @Transactional
    public Loan returnCopy(String barcode, Long librarianId) {
        BookCopy copy = catalogService.lockTitleAndCopy(barcode);
        Loan loan = loanRepository.findActiveLoanOfCopy(copy.getId())
                .orElseThrow(() -> new LoanRuleException("This copy is not on loan"));
        LocalDate today = LocalDate.now();
        UserAccount librarian = userAccountService.getAccount(librarianId);
        loan.close(today, librarian);
        copy.returnToShelf();
        reservationService.holdForNext(copy); // FR-23
        fineService.createOverdueFine(loan, today, librarian); // FR-27
        return loan;
    }

    /**
     * FR-20, see uml/seq-mark-lost.puml. The page with the button may be old: the copy may have been returned and
     * lent to someone else since then. So the loan must still be the active loan of its copy.
     */
    @Transactional
    public Loan markLost(Long loanId, Long librarianId) {
        String barcode = loanRepository.findBarcodeOfLoan(loanId).orElseThrow(LoanNotFoundException::new);
        BookCopy copy = catalogService.lockCopy(barcode);
        Loan loan = loanRepository.findActiveLoanOfCopy(copy.getId())
                .filter(activeLoan -> activeLoan.getId().equals(loanId))
                .orElseThrow(() -> new LoanRuleException("This loan is already closed"));
        UserAccount librarian = userAccountService.getAccount(librarianId);
        loan.markLost(librarian);
        copy.markLost();
        fineService.createLostFine(loan, librarian); // FR-28
        return loan;
    }

    /**
     * FR-18, see uml/seq-overdue-job.puml. A loan due today is still on time. Running it again changes nothing.
     *
     * @return how many loans became OVERDUE
     */
    @Transactional
    public int markOverdueLoans() {
        return loanRepository.markOverdue(LocalDate.now());
    }

    /** FR-19: the loans with status OVERDUE, the longest overdue first. */
    public List<Loan> getOverdueLoans() {
        return loanRepository.findOverdueLoans();
    }

    /** FR-16: the active loans of a member, the earliest due date first. */
    public List<Loan> getActiveLoans(Long memberId) {
        return loanRepository.findActiveLoans(memberId);
    }

    /** FR-15: the active loans of the member who is logged in. */
    public List<Loan> getOwnActiveLoans(Long accountId) {
        return getActiveLoans(memberService.getMemberByAccount(accountId).getId());
    }
}
