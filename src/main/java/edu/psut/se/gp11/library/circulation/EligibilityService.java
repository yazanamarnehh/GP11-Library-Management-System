package edu.psut.se.gp11.library.circulation;

import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.config.LendingPolicy;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.member.MemberService;

/** UC-12 Verify member eligibility, see uml/activity-checkout-eligibility.puml. */
@Service
@Transactional(readOnly = true)
public class EligibilityService {

    private final MemberService memberService;
    private final LoanRepository loanRepository;

    public EligibilityService(MemberService memberService, LoanRepository loanRepository) {
        this.memberService = memberService;
        this.loanRepository = loanRepository;
    }

    /** Does nothing when the member may borrow. Otherwise the first rule that fails gives the message (FR-13). */
    public void requireMayBorrow(Member member, LendingPolicy policy, LocalDate today) {
        memberService.requireEligible(member, today); // BR-07
        int activeLoans = loanRepository.countActiveLoans(member.getId());
        if (activeLoans >= policy.getMaxActiveLoans()) { // BR-02
            throw new LoanRuleException("Member has " + activeLoans + " active loans");
        }
    }

    /** As requireMayBorrow, without the loan limit: renewing does not add a loan (BR-02). */
    public void requireMayRenew(Member member, LocalDate today) {
        memberService.requireEligible(member, today); // BR-07
    }
}
