package edu.psut.se.gp11.library.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Unit test: logged-in users are compared by account, so the right sessions are ended (FR-11). */
class LoginUserTest {

    @Test
    void sameAccountIsTheSameUserAfterAnEmailChange() {
        assertThat(user(1L, "old@library.test")).isEqualTo(user(1L, "new@library.test"))
                .hasSameHashCodeAs(user(1L, "new@library.test"));
    }

    @Test
    void anotherAccountWithAReusedEmailIsAnotherUser() {
        assertThat(user(1L, "same@library.test")).isNotEqualTo(user(2L, "same@library.test"));
    }

    private static LoginUser user(Long accountId, String email) {
        UserAccount account = new UserAccount(email, "hash", Role.LIBRARIAN);
        ReflectionTestUtils.setField(account, "id", accountId);
        return new LoginUser(account);
    }
}
