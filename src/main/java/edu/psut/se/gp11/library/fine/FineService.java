package edu.psut.se.gp11.library.fine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.circulation.Loan;
import edu.psut.se.gp11.library.config.LendingPolicyService;
import edu.psut.se.gp11.library.member.MemberService;
import edu.psut.se.gp11.library.security.UserAccount;
import edu.psut.se.gp11.library.security.UserAccountService;

/** Fine use cases UC-25 to UC-28 (FR-27 to FR-30). */
@Service
@Transactional(readOnly = true)
public class FineService {

    private final FineRepository fineRepository;
    private final LendingPolicyService lendingPolicyService;
    private final MemberService memberService;
    private final UserAccountService userAccountService;

    public FineService(FineRepository fineRepository, LendingPolicyService lendingPolicyService,
            MemberService memberService, UserAccountService userAccountService) {
        this.fineRepository = fineRepository;
        this.lendingPolicyService = lendingPolicyService;
        this.memberService = memberService;
        this.userAccountService = userAccountService;
    }

    /**
     * FR-27 and BR-04, see uml/seq-fine-return.puml. The days late come from the dates, so they are right before the
     * daily overdue check has run. MANDATORY: the fine is saved together with the return, or not at all.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void createOverdueFine(Loan loan, LocalDate returnDate, UserAccount librarian) {
        BigDecimal price = loan.getCopy().getTitle().getReplacementPrice();
        create(loan, FineType.OVERDUE,
                lendingPolicyService.getPolicy().overdueFine(loan.daysOverdue(returnDate), price), librarian);
    }

    /** FR-28 and BR-08: the replacement price, instead of a fine for the late days. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void createLostFine(Loan loan, UserAccount librarian) {
        create(loan, FineType.LOST, loan.getCopy().getTitle().getReplacementPrice(), librarian);
    }

    /** Nothing to pay means no fine. */
    private void create(Loan loan, FineType type, BigDecimal amount, UserAccount librarian) {
        if (amount.signum() > 0) {
            fineRepository.save(new Fine(loan, type, amount, librarian));
        }
    }

    /** The fine of one loan, to show it after a return or after marking a copy as lost. */
    public Optional<Fine> getFineOfLoan(Long loanId) {
        return fineRepository.findByLoanId(loanId);
    }

    /** FR-29: all fines of a member, also paid and waived ones. */
    public List<Fine> getFines(Long memberId) {
        return fineRepository.findFines(memberId);
    }

    /** FR-30: the fines of the member who is logged in. */
    public List<Fine> getOwnFines(Long accountId) {
        return getFines(memberService.getMemberByAccount(accountId).getId());
    }

    /** What the member still owes over all fines (BR-05). */
    public BigDecimal getOutstandingTotal(Long memberId) {
        return fineRepository.sumOutstanding(memberId).setScale(3);
    }

    public static BigDecimal total(List<Fine> fines) {
        return fines.stream().map(Fine::outstanding).reduce(BigDecimal.ZERO.setScale(3), BigDecimal::add);
    }

    /** FR-29, see uml/seq-fine-payment.puml. */
    @Transactional
    public void recordPayment(Long fineId, BigDecimal amount, Long librarianId) {
        lock(fineId).applyPayment(amount, userAccountService.getAccount(librarianId));
    }

    /** FR-29 */
    @Transactional
    public void waive(Long fineId, String reason, Long librarianId) {
        lock(fineId).waive(reason, userAccountService.getAccount(librarianId));
    }

    private Fine lock(Long fineId) {
        return fineRepository.lockById(fineId).orElseThrow(FineNotFoundException::new);
    }
}
