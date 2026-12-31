package edu.psut.se.gp11.library.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.TestcontainersConfiguration;
import edu.psut.se.gp11.library.security.DuplicateEmailException;

/** Integration test: member pages, services and PostgreSQL together (FR-07, FR-08, FR-10). */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "LIBRARIAN")
@Import(TestcontainersConfiguration.class)
@Transactional
class MemberIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private MemberService memberService;
    @Autowired
    private EntityManager entityManager;

    @Test
    void registeredMemberGetsNumberAndCanLogIn() throws Exception {
        MvcResult result = mockMvc.perform(post("/librarian/members").with(csrf())
                        .param("fullName", "Lina Haddad").param("email", "Lina@library.test")
                        .param("phone", "0790000000").param("membershipExpiry", nextYear().toString()))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        String password = (String) result.getFlashMap().get("temporaryPassword");

        mockMvc.perform(get(result.getResponse().getRedirectedUrl()).flashAttrs(result.getFlashMap()))
                .andExpect(content().string(containsString("Lina Haddad")))
                .andExpect(content().string(containsString(password)));
        TestSecurityContextHolder.clearContext(); // the mock librarian leaves, the member logs in
        mockMvc.perform(formLogin().userParameter("email").user("lina@library.test").password(password))
                .andExpect(authenticated().withRoles("MEMBER"));
    }

    @Test
    void memberNumbersAreUniqueAndFormatted() {
        Member first = register("Lina", "lina@library.test");
        Member second = register("Omar", "omar@library.test");

        assertThat(first.getMemberNumber()).matches("M-\\d{6}");
        assertThat(second.getMemberNumber()).isNotEqualTo(first.getMemberNumber());
    }

    @Test
    void wrongRegistrationShowsMessages() throws Exception {
        register("Lina", "lina@library.test");

        mockMvc.perform(post("/librarian/members").with(csrf()).param("email", "not-an-email")
                        .param("membershipExpiry", LocalDate.now().toString()))
                .andExpect(content().string(containsString("Name is required")))
                .andExpect(content().string(containsString("Email is not valid")))
                .andExpect(content().string(containsString("The expiry date must be in the future")));
        mockMvc.perform(post("/librarian/members").with(csrf()).param("fullName", "Other")
                        .param("email", "LINA@library.test").param("membershipExpiry", nextYear().toString()))
                .andExpect(content().string(containsString("Email already in use")));
    }

    @Test
    void searchFindsPartOfNameEmailOrNumber() {
        Member lina = register("Lina Haddad", "lina@library.test");
        register("Omar Nasser", "omar@library.test");
        entityManager.flush();

        for (String term : new String[] {"HADD", "lina@", lina.getMemberNumber().toLowerCase()}) {
            assertThat(memberService.searchMembers(term)).as(term).extracting(Member::getFullName)
                    .containsExactly("Lina Haddad");
        }
        assertThat(memberService.searchMembers("library.test")).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void emptySearchAndNoMatchShowMessages() throws Exception {
        mockMvc.perform(get("/librarian/members").param("q", " "))
                .andExpect(content().string(containsString("Please enter a search term")));
        mockMvc.perform(get("/librarian/members").param("q", "nobody-has-this-name"))
                .andExpect(content().string(containsString("No members found")));
    }

    @Test
    void librarianEditsMember() throws Exception {
        Long id = register("Lina", "lina@library.test").getId();
        register("Omar", "omar@library.test");

        mockMvc.perform(post("/librarian/members/{id}", id).with(csrf())
                        .param("fullName", "Lina Khalil").param("email", "lk@library.test").param("phone", ""))
                .andExpect(flash().attribute("message", "Member updated"));
        entityManager.flush();
        entityManager.clear();

        assertThat(memberService.getMember(id).getFullName()).isEqualTo("Lina Khalil");
        assertThat(memberService.getMember(id).getUserAccount().getEmail()).isEqualTo("lk@library.test");

        MemberForm form = MemberForm.from(memberService.getMember(id));
        form.setEmail("omar@library.test");
        assertThatThrownBy(() -> memberService.updateMember(id, form)).isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void renewalNeedsALaterDate() throws Exception {
        Member member = register("Lina", "lina@library.test");
        String error = "The new expiry date must be in the future and after the current one";

        for (String date : new String[] {"", LocalDate.now().toString(), nextYear().toString()}) {
            mockMvc.perform(post("/librarian/members/{id}/renew", member.getId()).with(csrf()).param("newExpiry", date))
                    .andExpect(flash().attribute("error", error));
        }
        mockMvc.perform(post("/librarian/members/{id}/renew", member.getId()).with(csrf())
                        .param("newExpiry", nextYear().plusDays(1).toString()))
                .andExpect(flash().attribute("message", "Membership renewed"));

        assertThat(member.getMembershipExpiry()).isEqualTo(nextYear().plusDays(1));
    }

    @Test
    void librarianSuspendsAndReactivatesMember() throws Exception {
        Member member = register("Lina", "lina@library.test");

        mockMvc.perform(post("/librarian/members/{id}/suspend", member.getId()).with(csrf()));
        mockMvc.perform(get("/librarian/members/{id}", member.getId()))
                .andExpect(content().string(containsString("Suspended")));
        mockMvc.perform(post("/librarian/members/{id}/reactivate", member.getId()).with(csrf()));

        assertThat(member.isSuspended()).isFalse();
    }

    @Test
    void unknownMemberGivesNotFoundPage() throws Exception {
        mockMvc.perform(get("/librarian/members/999999"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Member not found")));
    }

    private Member register(String name, String email) {
        RegisterMemberForm form = new RegisterMemberForm();
        form.setFullName(name);
        form.setEmail(email);
        form.setMembershipExpiry(nextYear());
        return memberService.registerMember(form).member();
    }

    private static LocalDate nextYear() {
        return LocalDate.now().plusYears(1);
    }
}
