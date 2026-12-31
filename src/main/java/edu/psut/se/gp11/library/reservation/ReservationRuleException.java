package edu.psut.se.gp11.library.reservation;

/** A reservation rule refuses the action. The message is shown to the user. */
public class ReservationRuleException extends RuntimeException {

    public ReservationRuleException(String message) {
        super(message);
    }
}
