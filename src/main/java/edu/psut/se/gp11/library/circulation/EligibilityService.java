package edu.psut.se.gp11.library.circulation;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.config.LendingPolicy;
import edu.psut.se.gp11.library.fine.FineService;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.member.MemberService;

/** UC-12 Verify member eligibility, see uml/activity-checkout-eligibility.puml. */
@Service
@Transactional(readOnly = true)
public class EligibilityService {

    private final MemberService memberService;
    private final LoanRepository loanRepository;

    private final FineService fineService;

    public EligibilityService(MemberService memberService, LoanRepository loanRepository, FineService fineService) {
        this.memberService = memberService;
        this.loanRepository = loanRepository;
        this.fineService = fineService;
    }

    /** Does nothing when the member may borrow. Otherwise the first rule that fails gives the message (FR-13). */
    public void requireMayBorrow(Member member, LendingPolicy policy, LocalDate today) {
        memberService.requireEligible(member, today); // BR-07
        int activeLoans = loanRepository.countActiveLoans(member.getId());
        if (activeLoans >= policy.getMaxActiveLoans()) { // BR-02
            throw new LoanRuleException("Member has " + activeLoans + " active loans");
        }
        requireFinesWithinLimit(member, policy);
    }

    /** As requireMayBorrow, without the loan limit: renewing does not add a loan (BR-02). */
    public void requireMayRenew(Member member, LendingPolicy policy, LocalDate today) {
        memberService.requireEligible(member, today); // BR-07
        requireFinesWithinLimit(member, policy);
    }

    /** BR-05: owing exactly the limit is still allowed. */
    private void requireFinesWithinLimit(Member member, LendingPolicy policy) {
        BigDecimal owed = fineService.getOutstandingTotal(member.getId());
        BigDecimal limit = policy.getFineBlockThreshold();
        if (owed.compareTo(limit) > 0) {
            throw new LoanRuleException(
                    "Unpaid fines of " + owed + " JOD are above the limit of " + limit + " JOD");
        }
    }
}
