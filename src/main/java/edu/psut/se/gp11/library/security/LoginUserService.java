package edu.psut.se.gp11.library.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Finds the account for Spring Security during login, see uml/seq-member-login.puml. */
@Service
public class LoginUserService implements UserDetailsService {

    private final UserAccountRepository userAccountRepository;

    public LoginUserService(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return userAccountRepository.findByEmail(UserAccount.normalizeEmail(email))
                .map(LoginUser::new)
                .orElseThrow(() -> new UsernameNotFoundException("No account with this email"));
    }
}
