package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import edu.psut.se.gp11.library.security.Role;
import edu.psut.se.gp11.library.security.UserAccount;

/** Unit test: a new loan, its days remaining or overdue, and closing it (FR-14, FR-15, FR-17, FR-19, FR-20). */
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
    void lostLoanStoresLibrarianButNoReturnDate() {
        loan.markLost(librarian);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.LOST);
        assertThat(loan.getReturnDate()).isNull();
        assertThat(loan.getReturnedBy()).isSameAs(librarian);
        assertThat(loan.getReturnedAt()).isNotNull();
    }
}
