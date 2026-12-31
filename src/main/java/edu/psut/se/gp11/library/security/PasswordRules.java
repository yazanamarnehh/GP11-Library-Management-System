package edu.psut.se.gp11.library.security;

import java.nio.charset.StandardCharsets;

/** Length rule for passwords that users choose (UC-10). */
public final class PasswordRules {

    public static final String MESSAGE = "The password must have 8 to 72 characters (at most 36 in Arabic)";

    private static final int MIN_CHARACTERS = 8;

    /** BCrypt cannot use more than 72 bytes. An English letter takes 1 byte, an Arabic letter 2. */
    private static final int MAX_BYTES = 72;

    private PasswordRules() {
    }

    public static boolean isValid(String password) {
        return password != null
                && password.length() >= MIN_CHARACTERS
                && password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }
}
