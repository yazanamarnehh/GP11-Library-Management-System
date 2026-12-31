package edu.psut.se.gp11.library.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.TestcontainersConfiguration;

/** Integration test: login, logout, staff accounts and password change with real accounts (FR-09, FR-11, FR-12). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class LoginIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserAccountService userAccountService;
    @Autowired
    private UserAccountRepository userAccountRepository;

    @Test
    void correctPasswordLogsInWithTheRoleOfTheAccount() throws Exception {
        NewAccount librarian = userAccountService.createAccount("lib@library.test", Role.LIBRARIAN);

        login("LIB@library.test", librarian.temporaryPassword())
                .andExpect(redirectedUrl("/catalog/search"))
                .andExpect(authenticated().withRoles("LIBRARIAN"));
    }

    @Test
    void everyFailedLoginLooksTheSame() throws Exception {
        NewAccount librarian = userAccountService.createAccount("lib@library.test", Role.LIBRARIAN);
        NewAccount disabled = userAccountService.createAccount("off@library.test", Role.LIBRARIAN);
        userAccountService.disableStaffAccount(disabled.account().getId(), 0L);

        login("lib@library.test", "wrong-password").andExpect(redirectedUrl("/login?error")).andExpect(unauthenticated());
        login("nobody@library.test", librarian.temporaryPassword()).andExpect(redirectedUrl("/login?error"));
        login("off@library.test", disabled.temporaryPassword()).andExpect(redirectedUrl("/login?error"));
        mockMvc.perform(get("/login?error")).andExpect(content().string(containsString("Invalid email or password")));
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        NewAccount librarian = userAccountService.createAccount("lib@library.test", Role.LIBRARIAN);
        MockHttpSession session = sessionOf(librarian);

        mockMvc.perform(logout()).andExpect(redirectedUrl("/login?logout")).andExpect(unauthenticated());
        mockMvc.perform(post("/logout").session(session).with(csrf()));

        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void disablingAnAccountEndsItsSession() throws Exception {
        NewAccount librarian = userAccountService.createAccount("lib@library.test", Role.LIBRARIAN);
        MockHttpSession session = sessionOf(librarian);
        mockMvc.perform(get("/librarian/members").session(session)).andExpect(status().isOk());

        mockMvc.perform(post("/admin/accounts/{id}/disable", librarian.account().getId()).with(csrf()).with(user(admin())))
                .andExpect(flash().attribute("message", "Account disabled"));

        mockMvc.perform(get("/librarian/members").session(session)).andExpect(redirectedUrl("/login?ended"));
    }

    @Test
    void administratorCreatesStaffAccountThatCanLogIn() throws Exception {
        String password = (String) mockMvc.perform(post("/admin/accounts").with(csrf()).with(user(admin()))
                        .param("email", "new@library.test").param("role", "LIBRARIAN"))
                .andExpect(redirectedUrl("/admin/accounts"))
                .andReturn().getFlashMap().get("temporaryPassword");

        login("new@library.test", password).andExpect(authenticated().withRoles("LIBRARIAN"));
    }

    @Test
    void administratorCannotCreateMembersOrDuplicatesOrDisableSelf() throws Exception {
        LoginUser admin = admin();
        mockMvc.perform(post("/admin/accounts").with(csrf()).with(user(admin))
                        .param("email", "x@library.test").param("role", "MEMBER"))
                .andExpect(content().string(containsString("Choose LIBRARIAN or ADMIN")));
        mockMvc.perform(post("/admin/accounts").with(csrf()).with(user(admin))
                        .param("email", admin.getUsername()).param("role", "ADMIN"))
                .andExpect(content().string(containsString("Email already in use")));
        mockMvc.perform(post("/admin/accounts/{id}/disable", admin.getAccountId()).with(csrf()).with(user(admin)))
                .andExpect(flash().attribute("error", "You cannot disable your own account"));

        assertThat(userAccountRepository.existsByEmail("x@library.test")).isFalse();
    }

    @Test
    void userChangesOwnPassword() throws Exception {
        NewAccount librarian = userAccountService.createAccount("lib@library.test", Role.LIBRARIAN);
        LoginUser user = new LoginUser(librarian.account());

        changePassword(user, "wrong", "new-password", "new-password")
                .andExpect(content().string(containsString("Current password is wrong")));
        changePassword(user, librarian.temporaryPassword(), "new-password", "different")
                .andExpect(content().string(containsString("The new passwords do not match")));
        changePassword(user, librarian.temporaryPassword(), "new-password", "new-password")
                .andExpect(flash().attribute("message", "Password changed. Other devices are logged out."));

        login("lib@library.test", librarian.temporaryPassword()).andExpect(unauthenticated());
        login("lib@library.test", "new-password").andExpect(authenticated());
    }

    @Test
    void passwordChangeEndsOnlyTheOtherSessionsOfTheUser() throws Exception {
        NewAccount librarian = userAccountService.createAccount("lib@library.test", Role.LIBRARIAN);
        MockHttpSession own = sessionOf(librarian);
        MockHttpSession otherDevice = sessionOf(librarian);
        MockHttpSession otherUser = sessionOf(userAccountService.createAccount("two@library.test", Role.LIBRARIAN));

        // A refused change must not log anybody out
        sendPasswordForm(own, "wrong");
        mockMvc.perform(get("/librarian/members").session(otherDevice)).andExpect(status().isOk());

        sendPasswordForm(own, librarian.temporaryPassword());

        mockMvc.perform(get("/librarian/members").session(own)).andExpect(status().isOk());
        mockMvc.perform(get("/librarian/members").session(otherUser)).andExpect(status().isOk());
        mockMvc.perform(get("/librarian/members").session(otherDevice)).andExpect(redirectedUrl("/login?ended"));
    }

    private void sendPasswordForm(MockHttpSession session, String currentPassword) throws Exception {
        mockMvc.perform(post("/account/password").session(session).with(csrf())
                .param("currentPassword", currentPassword).param("newPassword", "new-password")
                .param("repeatedPassword", "new-password"));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(formLogin().userParameter("email").user(email).password(password));
    }

    private MockHttpSession sessionOf(NewAccount account) throws Exception {
        return (MockHttpSession) login(account.account().getEmail(), account.temporaryPassword())
                .andReturn().getRequest().getSession();
    }

    private ResultActions changePassword(LoginUser user, String current, String newPassword, String repeated)
            throws Exception {
        return mockMvc.perform(post("/account/password").with(csrf()).with(user(user))
                .param("currentPassword", current).param("newPassword", newPassword)
                .param("repeatedPassword", repeated));
    }

    private LoginUser admin() {
        return new LoginUser(userAccountService.createAccount("boss@library.test", Role.ADMIN).account());
    }
}
