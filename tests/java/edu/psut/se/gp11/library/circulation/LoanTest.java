package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import edu.psut.se.gp11.library.config.LendingPolicy;
import edu.psut.se.gp11.library.security.Role;
import edu.psut.se.gp11.library.security.UserAccount;

/** Unit test: a new loan, its days remaining or overdue, and closing it (FR-14, FR-15, FR-17, FR-19, FR-20), renewing it (FR-21, BR-03). */
class LoanTest {

    private static final LocalDate DUE = LocalDate.of(2027, 1, 14);

    private final Loan loan = new Loan(null, null, LocalDate.of(2026, 12, 31), DUE, null);
    private final UserAccount librarian = new UserAccount("desk@library.test", "hash", Role.LIBRARIAN);

    @Test
    void newLoanIsActive() {
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
        assertThat(loan.getCheckedOutAt()).isNotNull();
    }

    @Test
    void daysRemainingIsZeroOnTheDueDateAndNegativeAfterIt() {
        assertThat(loan.daysRemaining(LocalDate.of(2026, 12, 31))).isEqualTo(14);
        assertThat(loan.daysRemaining(DUE)).isZero();
        assertThat(loan.daysRemaining(DUE.plusDays(1))).isEqualTo(-1);
    }

    @Test
    void loanIsOverdueFromTheDayAfterTheDueDate() {
        assertThat(loan.isOverdue(DUE)).isFalse();
        assertThat(loan.daysOverdue(DUE.minusDays(5))).isZero();
        assertThat(loan.daysOverdue(DUE)).isZero();
        assertThat(loan.isOverdue(DUE.plusDays(1))).isTrue();
        assertThat(loan.daysOverdue(DUE.plusDays(1))).isEqualTo(1);
    }

    @Test
    void closedLoanStoresReturnDateAndLibrarian() {
        loan.close(DUE, librarian);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.RETURNED);
        assertThat(loan.getReturnDate()).isEqualTo(DUE);
        assertThat(loan.getReturnedBy()).isSameAs(librarian);
        assertThat(loan.getReturnedAt()).isNotNull();
    }

    @Test
    void renewalCountsTheNewDueDateFromTheDayOfTheRenewal() {
        LocalDate today = DUE.plusDays(3);
        ReflectionTestUtils.setField(loan, "status", LoanStatus.OVERDUE);

        loan.renew(policy(), today, librarian);

        assertThat(loan.getDueDate()).isEqualTo(today.plusDays(14));
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
        assertThat(loan.getRenewalCount()).isEqualTo(1);
        assertThat(loan.getLastRenewedBy()).isSameAs(librarian);
        assertThat(loan.getLastRenewedAt()).isNotNull();
    }

    @Test
    void loanCanBeRenewedTwiceButNotThreeTimes() {
        LendingPolicy policy = policy();
        loan.renew(policy, DUE, librarian);
        assertThat(loan.canRenew(policy)).isTrue();
        loan.renew(policy, DUE.plusDays(1), librarian);

        assertThat(loan.canRenew(policy)).isFalse();
        assertThatThrownBy(() -> loan.renew(policy, DUE.plusDays(2), librarian))
                .isInstanceOf(LoanRuleException.class)
                .hasMessage("Maximum renewals reached");
        assertThat(loan.getRenewalCount()).isEqualTo(2);
        assertThat(loan.getDueDate()).isEqualTo(DUE.plusDays(15));
    }

    @Test
    void closedLoanCannotBeRenewed() {
        loan.close(DUE, librarian);

        assertThat(loan.canRenew(policy())).isFalse();
        assertThatThrownBy(() -> loan.renew(policy(), DUE, librarian))
                .hasMessage("Only an active or overdue loan can be renewed");
        assertThat(loan.getDueDate()).isEqualTo(DUE);
    }

    /** The values of BR-03. */
    private static LendingPolicy policy() {
        LendingPolicy policy = mock(LendingPolicy.class);
        when(policy.getMaxRenewals()).thenReturn(2);
        when(policy.renewedDueDateFrom(any())).thenAnswer(call -> call.<LocalDate>getArgument(0).plusDays(14));
        return policy;
    }

    @Test
    void lostLoanStoresLibrarianButNoReturnDate() {
        loan.markLost(librarian);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.LOST);
        assertThat(loan.getReturnDate()).isNull();
        assertThat(loan.getReturnedBy()).isSameAs(librarian);
        assertThat(loan.getReturnedAt()).isNotNull();
    }
}
