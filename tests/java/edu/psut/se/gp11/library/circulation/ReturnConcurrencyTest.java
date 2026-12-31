package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Integration test: another action starts while a return is not saved yet (FR-17, FR-18, FR-20, NFR-03). */
class ReturnConcurrencyTest extends ConcurrencyTestBase {

    private Long loanId;

    @BeforeEach
    void lendCopy() {
        loanId = checkOut(lina, "B-1").getId();
    }

    @Test
    void loanIsClosedOnlyOnce() {
        Future<Loan> second = startDuring(this::returnCopy, () -> loanService.returnCopy("B-1", librarianId));

        assertRefused(second, "This copy is not on loan");
        assertThat(copyStatus("B-1")).isEqualTo("AVAILABLE");
    }

    @Test
    void returnedCopyCannotBecomeLost() {
        Future<Loan> second = startDuring(this::returnCopy, () -> loanService.markLost(loanId, librarianId));

        assertRefused(second, "This loan is already closed");
        assertThat(loanStatus()).isEqualTo("RETURNED");
        assertThat(copyStatus("B-1")).isEqualTo("AVAILABLE");
    }

    @Test
    void checkoutWaitsForTheReturnAndThenSucceeds() throws Exception {
        Future<Loan> second = startDuring(this::returnCopy, () -> checkOut(omar, "B-1"));

        assertThat(second.get(30, TimeUnit.SECONDS).getStatus()).isEqualTo(LoanStatus.ACTIVE);
        assertThat(copyStatus("B-1")).isEqualTo("ON_LOAN");
    }

    @Test
    void overdueCheckSkipsALoanThatIsBeingReturned() throws Exception {
        jdbcTemplate.update("UPDATE loan SET due_date = current_date - 3");

        Future<Integer> check = startDuring(this::returnCopy, () -> loanService.markOverdueLoans());

        assertThat(check.get(30, TimeUnit.SECONDS)).isZero();
        assertThat(loanStatus()).isEqualTo("RETURNED");
    }

    private void returnCopy() {
        loanService.returnCopy("B-1", librarianId);
    }

    private String loanStatus() {
        return jdbcTemplate.queryForObject("SELECT status FROM loan WHERE id = ?", String.class, loanId);
    }
}
