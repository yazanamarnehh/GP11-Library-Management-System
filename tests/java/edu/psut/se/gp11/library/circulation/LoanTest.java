package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/** Unit test: a new loan and its days remaining (FR-14, FR-15). */
class LoanTest {

    private static final LocalDate DUE = LocalDate.of(2027, 1, 14);

    private final Loan loan = new Loan(null, null, LocalDate.of(2026, 12, 31), DUE, null);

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
}
