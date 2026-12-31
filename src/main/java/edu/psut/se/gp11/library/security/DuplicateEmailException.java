package edu.psut.se.gp11.library.security;

/** Another account already has this email (FR-07, FR-11). */
public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException() {
        super("Email already in use");
    }
}
