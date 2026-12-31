package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.reservation.Reservation;
import edu.psut.se.gp11.library.reservation.ReservationService;

/** Integration test: two people change the queue of one title at the same moment (FR-22 to FR-25, NFR-03). */
class ReservationConcurrencyTest extends ConcurrencyTestBase {

    @Autowired
    private ReservationService reservationService;

    private Long smallTitleId;

    @BeforeEach
    void lendTheOnlyCopy() {
        smallTitleId = testData.title("9780132350884", "One Copy", "C-1");
        checkOut(lina, "C-1");
    }

    /** Without the lock on the title, Omar would wait although the copy is on the shelf. */
    @Test
    void reservationWaitsForAReturnAndIsThenRefused() {
        Future<Reservation> second = startDuring(this::returnCopy, () -> reserve(omar));

        assertRefused(second, "A copy of this title is available, so it cannot be reserved");
        assertThat(copyStatus("C-1")).isEqualTo("AVAILABLE");
    }

    @Test
    void returnWaitsForAReservationAndThenHoldsTheCopy() throws Exception {
        Future<Loan> second = startDuring(() -> reserve(omar),
                () -> loanService.returnCopy("C-1", librarianId));

        second.get(30, TimeUnit.SECONDS);
        assertThat(copyStatus("C-1")).isEqualTo("ON_HOLD");
        assertThat(reservationStatus()).isEqualTo("READY");
    }

    @Test
    void cancellationWaitsForAReturnAndThenReleasesTheCopy() throws Exception {
        Long reservationId = reserve(omar).getId();

        Future<Reservation> second = startDuring(this::returnCopy,
                () -> reservationService.cancelOwn(reservationId, omar.getUserAccount().getId()));

        second.get(30, TimeUnit.SECONDS);
        assertThat(copyStatus("C-1")).isEqualTo("AVAILABLE");
        assertThat(reservationStatus()).isEqualTo("CANCELLED");
    }

    private Reservation reserve(Member member) {
        return reservationService.reserve(smallTitleId, member.getUserAccount().getId());
    }

    private void returnCopy() {
        loanService.returnCopy("C-1", librarianId);
    }

    private String reservationStatus() {
        return jdbcTemplate.queryForObject("SELECT status FROM reservation", String.class);
    }
}
