package edu.psut.se.gp11.library.security;

/** An account rule refuses the action. The message is shown to the user. */
public class AccountRuleException extends RuntimeException {

    public AccountRuleException(String message) {
        super(message);
    }
}
