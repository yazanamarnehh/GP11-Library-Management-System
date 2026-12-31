package edu.psut.se.gp11.library.circulation;

/** A lending rule refuses the action. The message is shown to the user. */
public class LoanRuleException extends RuntimeException {

    public LoanRuleException(String message) {
        super(message);
    }
}
