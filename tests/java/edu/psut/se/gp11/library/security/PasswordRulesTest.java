package edu.psut.se.gp11.library.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Unit test: password length at its limits (FR-12). */
class PasswordRulesTest {

    @Test
    void needsAtLeastEightCharacters() {
        assertThat(PasswordRules.isValid(null)).isFalse();
        assertThat(PasswordRules.isValid("1234567")).isFalse();
        assertThat(PasswordRules.isValid("12345678")).isTrue();
    }

    @Test
    void allowsAtMost72Bytes() {
        assertThat(PasswordRules.isValid("a".repeat(72))).isTrue();
        assertThat(PasswordRules.isValid("a".repeat(73))).isFalse();
    }

    /** An Arabic letter takes 2 bytes, so 37 letters are 74 bytes. */
    @Test
    void countsBytesAndNotCharacters() {
        assertThat(PasswordRules.isValid("ب".repeat(36))).isTrue();
        assertThat(PasswordRules.isValid("ب".repeat(37))).isFalse();
    }
}
