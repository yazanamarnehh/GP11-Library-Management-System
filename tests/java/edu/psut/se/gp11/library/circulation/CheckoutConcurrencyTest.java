package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.Executors;

import org.junit.jupiter.api.Test;

import edu.psut.se.gp11.library.catalog.CopyStatus;

/** Integration test: another action starts while a checkout is not saved yet (NFR-03, BR-02). */
class CheckoutConcurrencyTest extends ConcurrencyTestBase {

    @Test
    void sameCopyIsLentOnlyOnce() {
        assertRefusedDuringCheckout("B-1", () -> checkOut(omar, "B-1"), "Copy is not available for loan");

        assertThat(countLoans()).isEqualTo(1);
    }

    @Test
    void memberWithFourLoansGetsOnlyOneMore() {
        for (int i = 1; i <= 4; i++) {
            checkOut(lina, "B-" + i);
        }

        assertRefusedDuringCheckout("B-5", () -> checkOut(lina, "B-6"), "Member has 5 active loans");

        assertThat(countLoans()).isEqualTo(5);
    }

    @Test
    void copyStatusChangeCannotOverwriteOnLoan() {
        Long copyId = jdbcTemplate.queryForObject("SELECT id FROM book_copy WHERE barcode = 'B-1'", Long.class);

        assertRefusedDuringCheckout("B-1",
                () -> catalogService.changeCopyStatus(titleId, copyId, CopyStatus.DAMAGED), "Copy is on loan or on hold");

        assertThat(copyStatus("B-1")).isEqualTo("ON_LOAN");
    }

    @Test
    void titleCannotBeDeactivatedDuringCheckout() {
        assertRefusedDuringCheckout("B-1", () -> catalogService.deactivateTitle(titleId),
                "Title has copies on loan or on hold");
    }

    /** Lina borrows the copy; the second action starts before that checkout is saved. */
    private void assertRefusedDuringCheckout(String barcode, Runnable secondAction, String reason) {
        assertRefused(startDuring(() -> checkOut(lina, barcode), Executors.callable(secondAction)), reason);
    }
}
