package edu.psut.se.gp11.library.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/** Unit test: the state changes of uml/state-reservation.puml and the hold period (FR-23 to FR-26, BR-06). */
class ReservationTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 31, 10, 0);

    private final Reservation reservation = new Reservation(null, null, NOW);

    @Test
    void newReservationIsWaiting() {
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.WAITING);
        assertThat(reservation.isActive()).isTrue();
    }

    @Test
    void readyReservationCanBeCollected() {
        reservation.makeReady(null, NOW, NOW.plusDays(3));
        reservation.fulfil();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.FULFILLED);
        assertThat(reservation.isActive()).isFalse();
    }

    @Test
    void waitingReservationCannotBeCollectedOrExpire() {
        assertThatThrownBy(reservation::fulfil).isInstanceOf(ReservationRuleException.class);
        assertThatThrownBy(reservation::expire).isInstanceOf(ReservationRuleException.class);
    }

    @Test
    void closedReservationCannotBeCancelledAgain() {
        reservation.cancel();

        assertThatThrownBy(reservation::cancel).hasMessage("This reservation is already closed");
    }

    @Test
    void holdExpiresExactlyAtItsEnd() {
        reservation.makeReady(null, NOW, NOW.plusDays(3));

        assertThat(reservation.isHoldExpired(NOW.plusDays(3).minusSeconds(1))).isFalse();
        assertThat(reservation.isHoldExpired(NOW.plusDays(3))).isTrue();
    }
}
