package edu.psut.se.gp11.library.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Creates the first administrator when the application starts, because only an administrator can create
 * staff accounts (FR-11). The email and password come from the local .env file (NFR-10).
 */
@Component
public class InitialAdminCreator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InitialAdminCreator.class);

    private final UserAccountService userAccountService;
    private final String email;
    private final String password;

    public InitialAdminCreator(UserAccountService userAccountService,
            @Value("${ADMIN_EMAIL:}") String email, @Value("${ADMIN_PASSWORD:}") String password) {
        this.userAccountService = userAccountService;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userAccountService.hasAdministrator()) {
            return;
        }
        if (email.isBlank() || password.isBlank()) {
            log.warn("There is no administrator. Set ADMIN_EMAIL and ADMIN_PASSWORD in .env and start again.");
            return;
        }
        try {
            userAccountService.createFirstAdministrator(email, password);
            log.info("The first administrator was created from ADMIN_EMAIL.");
        } catch (AccountRuleException | DuplicateEmailException e) {
            log.warn("The first administrator was not created: {}", e.getMessage());
        }
    }
}
