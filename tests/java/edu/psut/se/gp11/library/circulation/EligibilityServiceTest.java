package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import edu.psut.se.gp11.library.config.LendingPolicy;
import edu.psut.se.gp11.library.fine.FineService;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.member.MemberRuleException;
import edu.psut.se.gp11.library.member.MemberService;

/** Unit test: UC-12 at the limits of loans and fines (FR-13, FR-21, BR-02, BR-05, BR-07). */
@ExtendWith(MockitoExtension.class)
class EligibilityServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 31);

    @Mock
    private MemberService memberService;
    @Mock
    private LoanRepository loanRepository;
    @Mock
    private FineService fineService;
    @InjectMocks
    private EligibilityService eligibilityService;

    private final LendingPolicy policy = mock(LendingPolicy.class);
    private final Member member = new Member("M-000001", "Lina", null, TODAY, null);

    @ParameterizedTest
    @ValueSource(ints = {0, 4})
    void memberBelowTheLimitMayBorrow(int activeLoans) {
        when(policy.getMaxActiveLoans()).thenReturn(5);
        when(loanRepository.countActiveLoans(any())).thenReturn(activeLoans);
        owes("0.000");

        assertThatCode(() -> eligibilityService.requireMayBorrow(member, policy, TODAY)).doesNotThrowAnyException();
    }

    @Test
    void memberAtTheLimitIsRefused() {
        when(policy.getMaxActiveLoans()).thenReturn(5);
        when(loanRepository.countActiveLoans(any())).thenReturn(5);

        assertThatThrownBy(() -> eligibilityService.requireMayBorrow(member, policy, TODAY))
                .isInstanceOf(LoanRuleException.class)
                .hasMessage("Member has 5 active loans");
    }

    /** Renewing does not add a loan, so the loans are not even counted. */
    @Test
    void loanLimitDoesNotStopARenewal() {
        owes("0.000");

        assertThatCode(() -> eligibilityService.requireMayRenew(member, policy, TODAY)).doesNotThrowAnyException();
        verifyNoInteractions(loanRepository);
    }

    @Test
    void owingExactlyTheLimitIsAllowed() {
        owes("5.000");

        assertThatCode(() -> eligibilityService.requireMayRenew(member, policy, TODAY)).doesNotThrowAnyException();
    }

    @Test
    void owingMoreThanTheLimitIsRefused() {
        owes("5.001");

        assertThatThrownBy(() -> eligibilityService.requireMayRenew(member, policy, TODAY))
                .isInstanceOf(LoanRuleException.class)
                .hasMessage("Unpaid fines of 5.001 JOD are above the limit of 5.000 JOD");
    }

    @Test
    void membershipIsCheckedBeforeTheLoanLimit() {
        doThrow(new MemberRuleException("Member is suspended")).when(memberService).requireEligible(member, TODAY);

        assertThatThrownBy(() -> eligibilityService.requireMayBorrow(member, policy, TODAY))
                .hasMessage("Member is suspended");
        verifyNoInteractions(loanRepository, fineService);
    }

    private void owes(String amount) {
        when(fineService.getOutstandingTotal(any())).thenReturn(new BigDecimal(amount));
        when(policy.getFineBlockThreshold()).thenReturn(new BigDecimal("5.000"));
    }
}
