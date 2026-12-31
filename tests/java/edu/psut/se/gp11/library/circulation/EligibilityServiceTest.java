package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import edu.psut.se.gp11.library.config.LendingPolicy;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.member.MemberRuleException;
import edu.psut.se.gp11.library.member.MemberService;

/** Unit test: UC-12 at the limit of 5 loans (FR-13, FR-21, BR-02, BR-07). */
@ExtendWith(MockitoExtension.class)
class EligibilityServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 31);

    @Mock
    private MemberService memberService;
    @Mock
    private LoanRepository loanRepository;
    @InjectMocks
    private EligibilityService eligibilityService;

    private final LendingPolicy policy = mock(LendingPolicy.class);
    private final Member member = new Member("M-000001", "Lina", null, TODAY, null);

    @ParameterizedTest
    @ValueSource(ints = {0, 4})
    void memberBelowTheLimitMayBorrow(int activeLoans) {
        when(policy.getMaxActiveLoans()).thenReturn(5);
        when(loanRepository.countActiveLoans(any())).thenReturn(activeLoans);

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
        assertThatCode(() -> eligibilityService.requireMayRenew(member, TODAY)).doesNotThrowAnyException();
        verifyNoInteractions(loanRepository);
    }

    @Test
    void membershipIsCheckedBeforeTheLoanLimit() {
        doThrow(new MemberRuleException("Member is suspended")).when(memberService).requireEligible(member, TODAY);

        assertThatThrownBy(() -> eligibilityService.requireMayBorrow(member, policy, TODAY))
                .hasMessage("Member is suspended");
        verifyNoInteractions(loanRepository);
    }
}
