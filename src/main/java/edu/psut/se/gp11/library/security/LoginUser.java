package edu.psut.se.gp11.library.security;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/** The logged-in user that Spring Security keeps in the session. */
public class LoginUser extends User {

    private final Long accountId;

    public LoginUser(UserAccount account) {
        super(account.getEmail(), account.getPasswordHash(), account.isEnabled(), true, true, true,
                AuthorityUtils.createAuthorityList("ROLE_" + account.getRole()));
        this.accountId = account.getId();
    }

    public Long getAccountId() {
        return accountId;
    }

    /**
     * The session registry uses these methods to find the sessions of a user. The account id never changes,
     * but an email can be changed and then used by another account.
     */
    @Override
    public boolean equals(Object other) {
        return other instanceof LoginUser user && accountId.equals(user.accountId);
    }

    @Override
    public int hashCode() {
        return accountId.hashCode();
    }
}
