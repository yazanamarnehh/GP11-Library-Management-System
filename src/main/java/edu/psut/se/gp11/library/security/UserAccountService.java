package edu.psut.se.gp11.library.security;

import java.security.SecureRandom;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Accounts and passwords (FR-07, FR-11, FR-12). */
@Service
@Transactional(readOnly = true)
public class UserAccountService {

    private static final List<Role> STAFF_ROLES = List.of(Role.LIBRARIAN, Role.ADMIN);

    /** Letters and digits that are easy to read aloud: without 0/O, 1/l/I. */
    private static final String PASSWORD_CHARACTERS = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    private static final int TEMPORARY_PASSWORD_LENGTH = 12;

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionRegistry sessionRegistry;
    private final SecureRandom random = new SecureRandom();

    public UserAccountService(UserAccountRepository userAccountRepository, PasswordEncoder passwordEncoder,
            SessionRegistry sessionRegistry) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionRegistry = sessionRegistry;
    }

    /** Creates an account with a random temporary password, which only the caller gets to see. */
    @Transactional
    public NewAccount createAccount(String email, Role role) {
        String temporaryPassword = randomPassword();
        return new NewAccount(saveNewAccount(email, temporaryPassword, role), temporaryPassword);
    }

    /** Creates the first administrator at startup. Does nothing if there already is one. */
    @Transactional
    public void createFirstAdministrator(String email, String password) {
        if (hasAdministrator()) {
            return;
        }
        if (!PasswordRules.isValid(password)) {
            throw new AccountRuleException(PasswordRules.MESSAGE);
        }
        saveNewAccount(email, password, Role.ADMIN);
    }

    public boolean hasAdministrator() {
        return userAccountRepository.existsByRole(Role.ADMIN);
    }

    public List<UserAccount> getStaffAccounts() {
        return userAccountRepository.findByRoleInOrderByEmail(STAFF_ROLES);
    }

    /** FR-11. Also ends the sessions of the disabled user, so the change works at once. */
    @Transactional
    public void disableStaffAccount(Long accountId, Long ownAccountId) {
        if (accountId.equals(ownAccountId)) {
            throw new AccountRuleException("You cannot disable your own account");
        }
        getStaffAccount(accountId).disable();
        endSessions(accountId, null);
    }

    /** FR-11 */
    @Transactional
    public void enableStaffAccount(Long accountId) {
        getStaffAccount(accountId).enable();
    }

    /** FR-08: a member's email is the login email. */
    @Transactional
    public void changeEmail(Long accountId, String newEmail) {
        UserAccount account = getAccount(accountId);
        if (account.getEmail().equals(UserAccount.normalizeEmail(newEmail))) {
            return;
        }
        requireUnusedEmail(newEmail);
        account.changeEmail(newEmail);
        save(account);
    }

    /**
     * FR-12. Also ends the user's other sessions, so nobody stays logged in with the old password.
     * The session with the given id, where the password was changed, continues.
     */
    @Transactional
    public void changePassword(Long accountId, String currentPassword, String newPassword,
            String currentSessionId) {
        UserAccount account = getAccount(accountId);
        if (!passwordEncoder.matches(currentPassword, account.getPasswordHash())) {
            throw new AccountRuleException("Current password is wrong");
        }
        if (!PasswordRules.isValid(newPassword)) {
            throw new AccountRuleException(PasswordRules.MESSAGE);
        }
        account.changePassword(passwordEncoder.encode(newPassword));
        endSessions(accountId, currentSessionId);
    }

    private UserAccount saveNewAccount(String email, String password, Role role) {
        requireUnusedEmail(email);
        return save(new UserAccount(email, passwordEncoder.encode(password), role));
    }

    private void requireUnusedEmail(String email) {
        if (userAccountRepository.existsByEmail(UserAccount.normalizeEmail(email))) {
            throw new DuplicateEmailException();
        }
    }

    private UserAccount save(UserAccount account) {
        try {
            return userAccountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException e) {
            // Someone else used the same email after our check: the UNIQUE constraint stopped us.
            throw new DuplicateEmailException();
        }
    }

    public UserAccount getAccount(Long accountId) {
        return userAccountRepository.findById(accountId).orElseThrow(AccountNotFoundException::new);
    }

    /** Member accounts are not managed by the administrator, so they count as "not found" here. */
    private UserAccount getStaffAccount(Long accountId) {
        UserAccount account = getAccount(accountId);
        if (!STAFF_ROLES.contains(account.getRole())) {
            throw new AccountNotFoundException();
        }
        return account;
    }

    /** Ends all sessions of the account except one; null ends all of them. */
    private void endSessions(Long accountId, String sessionIdToKeep) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof LoginUser user && user.getAccountId().equals(accountId)) {
                sessionRegistry.getAllSessions(user, false).stream()
                        .filter(session -> !session.getSessionId().equals(sessionIdToKeep))
                        .forEach(SessionInformation::expireNow);
            }
        }
    }

    private String randomPassword() {
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < TEMPORARY_PASSWORD_LENGTH; i++) {
            password.append(PASSWORD_CHARACTERS.charAt(random.nextInt(PASSWORD_CHARACTERS.length())));
        }
        return password.toString();
    }
}
