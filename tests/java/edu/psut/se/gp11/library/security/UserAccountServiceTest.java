package edu.psut.se.gp11.library.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Unit test: account rules with a mocked repository (FR-07, FR-11, FR-12, NFR-01). */
class UserAccountServiceTest {

    private final UserAccountRepository repository = mock(UserAccountRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4); // 4 = fastest, for tests only
    private final UserAccountService service =
            new UserAccountService(repository, passwordEncoder, new SessionRegistryImpl());

    @BeforeEach
    void saveReturnsTheAccount() {
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void newAccountStoresOnlyTheHashOfTheTemporaryPassword() {
        NewAccount created = service.createAccount(" Lina@Library.Test ", Role.MEMBER);

        UserAccount account = created.account();
        assertThat(account.getEmail()).isEqualTo("lina@library.test");
        assertThat(account.isEnabled()).isTrue();
        assertThat(created.temporaryPassword()).hasSize(12);
        assertThat(account.getPasswordHash()).startsWith("$2").doesNotContain(created.temporaryPassword());
        assertThat(passwordEncoder.matches(created.temporaryPassword(), account.getPasswordHash())).isTrue();
    }

    @Test
    void usedEmailIsRefusedInAnyCase() {
        when(repository.existsByEmail("lina@library.test")).thenReturn(true);

        assertThatThrownBy(() -> service.createAccount("LINA@library.test", Role.MEMBER))
                .isInstanceOf(DuplicateEmailException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    /** Two people use the same email at the same moment: the check passes, the database refuses. */
    @Test
    void duplicateFoundByTheDatabaseIsReported() {
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> service.createAccount("lina@library.test", Role.MEMBER))
                .isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void passwordChangeNeedsTheCurrentPasswordAndAValidNewOne() {
        UserAccount account = new UserAccount("a@library.test", passwordEncoder.encode("old-password"), Role.MEMBER);
        when(repository.findById(1L)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> service.changePassword(1L, "wrong", "new-password", "session"))
                .isInstanceOf(AccountRuleException.class).hasMessage("Current password is wrong");
        assertThatThrownBy(() -> service.changePassword(1L, "old-password", "short", "session"))
                .isInstanceOf(AccountRuleException.class).hasMessage(PasswordRules.MESSAGE);

        service.changePassword(1L, "old-password", "new-password", "session");

        assertThat(passwordEncoder.matches("new-password", account.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches("old-password", account.getPasswordHash())).isFalse();
    }

    @Test
    void administratorCannotDisableOwnAccount() {
        assertThatThrownBy(() -> service.disableStaffAccount(1L, 1L))
                .isInstanceOf(AccountRuleException.class).hasMessage("You cannot disable your own account");
    }

    @Test
    void memberAccountIsNotManagedAsStaff() {
        when(repository.findById(5L)).thenReturn(Optional.of(new UserAccount("m@library.test", "hash", Role.MEMBER)));

        assertThatThrownBy(() -> service.disableStaffAccount(5L, 1L)).isInstanceOf(AccountNotFoundException.class);
        assertThatThrownBy(() -> service.enableStaffAccount(5L)).isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void firstAdministratorIsCreatedOnlyOnce() {
        service.createFirstAdministrator("admin@library.test", "long-password");
        verify(repository).saveAndFlush(any());

        when(repository.existsByRole(Role.ADMIN)).thenReturn(true);
        service.createFirstAdministrator("second@library.test", "long-password");
        verify(repository).saveAndFlush(any()); // still only the first one
    }
}
