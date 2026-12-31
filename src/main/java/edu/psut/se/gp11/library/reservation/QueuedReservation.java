package edu.psut.se.gp11.library.reservation;

/** One row of the page My reservations (FR-25). @param position 1 is the next in the queue; 0 when not waiting */
public record QueuedReservation(Reservation reservation, int position) {
}
