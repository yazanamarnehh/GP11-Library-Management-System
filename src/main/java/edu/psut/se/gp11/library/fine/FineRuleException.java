package edu.psut.se.gp11.library.fine;

/** A rule about fines refuses the action. The message is shown to the user. */
public class FineRuleException extends RuntimeException {

    public FineRuleException(String message) {
        super(message);
    }
}
