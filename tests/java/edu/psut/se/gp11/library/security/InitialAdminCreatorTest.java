package edu.psut.se.gp11.library.security;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

/** Unit test: the first administrator at startup (FR-11). */
class InitialAdminCreatorTest {

    private final UserAccountService service = mock(UserAccountService.class);

    @Test
    void createsAdministratorFromTheSettings() {
        new InitialAdminCreator(service, "admin@library.test", "long-password").run(null);

        verify(service).createFirstAdministrator("admin@library.test", "long-password");
    }

    @Test
    void doesNothingWhenAnAdministratorExistsOrSettingsAreMissing() {
        new InitialAdminCreator(service, "admin@library.test", "").run(null);
        when(service.hasAdministrator()).thenReturn(true);
        new InitialAdminCreator(service, "admin@library.test", "long-password").run(null);

        verify(service, never()).createFirstAdministrator(any(), any());
    }

    /** A bad password in .env gives a warning, but the catalog must still start. */
    @Test
    void badSettingsDoNotStopTheApplication() {
        doThrow(new AccountRuleException("too short")).when(service).createFirstAdministrator(any(), any());

        assertThatNoException().isThrownBy(
                () -> new InitialAdminCreator(service, "admin@library.test", "short").run(null));
    }
}
