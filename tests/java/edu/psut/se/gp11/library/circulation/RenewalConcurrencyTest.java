package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Integration test: a renewal starts while another action on the loan is not saved yet (FR-21, BR-03, NFR-03). */
class RenewalConcurrencyTest extends ConcurrencyTestBase {

    private Long loanId;

    @BeforeEach
    void lendCopy() {
        loanId = checkOut(lina, "B-1").getId();
    }

    @Test
    void theLastRenewalCannotBeUsedTwice() {
        loanService.renewLoan(loanId, librarianId);

        Future<Loan> second = startDuring(this::renew, () -> loanService.renewLoan(loanId, librarianId));

        assertRefused(second, "Maximum renewals reached");
        assertThat(jdbcTemplate.queryForObject("SELECT renewal_count FROM loan", Integer.class)).isEqualTo(2);
    }

    @Test
    void renewalWaitsForAReturnAndIsThenRefused() {
        Future<Loan> second = startDuring(() -> loanService.returnCopy("B-1", librarianId),
                () -> loanService.renewLoan(loanId, librarianId));

        assertRefused(second, "Only an active or overdue loan can be renewed");
        assertThat(jdbcTemplate.queryForObject("SELECT status FROM loan", String.class)).isEqualTo("RETURNED");
    }

    private void renew() {
        loanService.renewLoan(loanId, librarianId);
    }
}
