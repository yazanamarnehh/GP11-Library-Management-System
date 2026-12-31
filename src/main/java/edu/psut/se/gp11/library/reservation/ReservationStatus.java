package edu.psut.se.gp11.library.reservation;

/** See uml/state-reservation.puml. WAITING and READY are active; the other three are final. */
public enum ReservationStatus {
    WAITING,
    READY,
    FULFILLED,
    CANCELLED,
    EXPIRED
}
