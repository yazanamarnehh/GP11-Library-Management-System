package edu.psut.se.gp11.library.circulation;

import java.time.LocalDate;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.catalog.BookCopy;
import edu.psut.se.gp11.library.catalog.CatalogService;
import edu.psut.se.gp11.library.config.LendingPolicy;
import edu.psut.se.gp11.library.config.LendingPolicyService;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.member.MemberService;
import edu.psut.se.gp11.library.security.UserAccount;
import edu.psut.se.gp11.library.security.UserAccountService;

/** Borrowing use cases UC-11, UC-13 and UC-14 (FR-13 to FR-16). */
@Service
@Transactional(readOnly = true)
public class LoanService {

    private final LoanRepository loanRepository;
    private final EligibilityService eligibilityService;
    private final MemberService memberService;
    private final CatalogService catalogService;
    private final LendingPolicyService lendingPolicyService;
    private final UserAccountService userAccountService;

    public LoanService(LoanRepository loanRepository, EligibilityService eligibilityService,
            MemberService memberService, CatalogService catalogService, LendingPolicyService lendingPolicyService,
            UserAccountService userAccountService) {
        this.loanRepository = loanRepository;
        this.eligibilityService = eligibilityService;
        this.memberService = memberService;
        this.catalogService = catalogService;
        this.lendingPolicyService = lendingPolicyService;
        this.userAccountService = userAccountService;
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

    /** FR-16: the active loans of a member, the earliest due date first. */
    public List<Loan> getActiveLoans(Long memberId) {
        return loanRepository.findActiveLoans(memberId);
    }

    /** FR-15: the active loans of the member who is logged in. */
    public List<Loan> getOwnActiveLoans(Long accountId) {
        return getActiveLoans(memberService.getMemberByAccount(accountId).getId());
    }
}
