package edu.psut.se.gp11.library.member;

/** A member rule refuses the action. The message is shown to the user. */
public class MemberRuleException extends RuntimeException {

    public MemberRuleException(String message) {
        super(message);
    }
}
