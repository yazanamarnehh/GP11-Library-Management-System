package edu.psut.se.gp11.library.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import edu.psut.se.gp11.library.TestcontainersConfiguration;

/** Integration test: the page access table of docs/architecture.md (FR-09, NFR-01). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PageAccessTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {"/catalog/search", "/login", "/css/style.css", "/api/health"})
    void guestOpensPublicPages(String page) throws Exception {
        mockMvc.perform(get(page)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/account/password", "/member/loans", "/librarian/members", "/librarian/titles/new",
            "/admin/accounts", "/not-in-the-table"})
    void guestIsSentToLogin(String page) throws Exception {
        mockMvc.perform(get(page)).andExpect(redirectedUrl("/login"));
    }

    @ParameterizedTest
    @CsvSource({
            "LIBRARIAN, /librarian/members, 200",
            "LIBRARIAN, /librarian/titles/new, 200",
            "LIBRARIAN, /librarian/checkout, 200",
            "LIBRARIAN, /librarian/return, 200",
            "LIBRARIAN, /librarian/overdue, 200",
            "LIBRARIAN, /admin/accounts, 403",
            "LIBRARIAN, /member/loans, 403",
            "ADMIN, /admin/accounts, 200",
            "ADMIN, /librarian/members, 403",
            "ADMIN, /librarian/titles/new, 403",
            "ADMIN, /librarian/checkout, 403",
            "ADMIN, /member/loans, 403",
            "MEMBER, /librarian/members, 403",
            "MEMBER, /librarian/titles/new, 403",
            "MEMBER, /librarian/checkout, 403",
            "MEMBER, /librarian/members/1/loans, 403",
            "MEMBER, /librarian/return, 403",
            "MEMBER, /librarian/overdue, 403",
            "ADMIN, /librarian/overdue, 403",
            "MEMBER, /admin/accounts, 403",
            "MEMBER, /librarian/members/1/fines, 403",
            "ADMIN, /librarian/members/1/fines, 403",
            "LIBRARIAN, /member/fines, 403",
            "LIBRARIAN, /member/reservations, 403",
            "ADMIN, /member/reservations, 403",
            "MEMBER, /account/password, 200",
            "ADMIN, /not-in-the-table, 403"})
    void eachRoleOpensOnlyItsOwnPages(String role, String page, int expectedStatus) throws Exception {
        mockMvc.perform(get(page).with(user("test").roles(role))).andExpect(status().is(expectedStatus));
    }

    /** Reading is not enough: the changes themselves must be refused too. */
    @ParameterizedTest
    @CsvSource({
            "MEMBER, /librarian/titles", "MEMBER, /librarian/titles/1/deactivate",
            "MEMBER, /librarian/titles/1/copies", "MEMBER, /librarian/members",
            "MEMBER, /librarian/members/1/suspend", "MEMBER, /admin/accounts",
            "MEMBER, /librarian/checkout", "ADMIN, /librarian/checkout",
            "MEMBER, /librarian/return", "ADMIN, /librarian/return",
            "MEMBER, /librarian/overdue/check", "MEMBER, /librarian/loans/1/lost",
            "MEMBER, /librarian/loans/1/renew", "ADMIN, /librarian/loans/1/renew",
            "LIBRARIAN, /member/loans/1/renew", "ADMIN, /member/loans/1/renew",
            "LIBRARIAN, /member/titles/1/reserve", "ADMIN, /member/reservations/1/cancel",
            "MEMBER, /librarian/fines/1/payments", "ADMIN, /librarian/fines/1/payments",
            "MEMBER, /librarian/fines/1/waive", "ADMIN, /librarian/fines/1/waive",
            "ADMIN, /librarian/members/1/suspend", "LIBRARIAN, /admin/accounts",
            "LIBRARIAN, /admin/accounts/1/disable"})
    void otherRolesCannotSendForms(String role, String address) throws Exception {
        mockMvc.perform(post(address).with(csrf()).with(user("test").roles(role))).andExpect(status().isForbidden());
    }

    @Test
    void formWithoutCsrfTokenIsRefused() throws Exception {
        mockMvc.perform(post("/librarian/members").with(user("test").roles("LIBRARIAN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void menuShowsOnlyTheActionsOfTheRole() throws Exception {
        mockMvc.perform(get("/catalog/search"))
                .andExpect(content().string(containsString("Log in")))
                .andExpect(content().string(not(containsString("Add title"))))
                .andExpect(content().string(not(containsString("Log out"))));
        mockMvc.perform(get("/catalog/search").with(user("test").roles("LIBRARIAN")))
                .andExpect(content().string(containsString("Add title")))
                .andExpect(content().string(containsString("Log out")))
                .andExpect(content().string(not(containsString("Staff accounts"))));
    }
}
