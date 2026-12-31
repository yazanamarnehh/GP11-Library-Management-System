package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Date;
import java.time.LocalDate;
import java.util.Map;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.TestcontainersConfiguration;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.security.LoginUser;
import edu.psut.se.gp11.library.security.UserAccount;

/**
 * Integration test: renewal pages, services and PostgreSQL together (FR-21, BR-03, BR-07, NFR-01, NFR-09). The rows
 * R1 to R7 are those of the decision table in docs/architecture.md; R4 and R6 come with v0.7.0 and v0.6.0.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, BorrowingTestData.class})
@Transactional
class RenewalIntegrationTest {

    private static final LocalDate TODAY = LocalDate.now();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private BorrowingTestData testData;
    @Autowired
    private LoanService loanService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManager entityManager;

    private UserAccount librarian;
    private Member lina;
    private Member omar;

    @BeforeEach
    void createData() {
        librarian = testData.librarian();
        lina = testData.member("Lina Haddad", "lina@library.test");
        omar = testData.member("Omar Saleh", "omar@library.test");
        testData.title("9780306406157", "Java Basics", "B-1", "B-2");
        saveAndClear();
    }

    @Test
    void r7MemberRenewsOwnLoan() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY.plusDays(2));

        renewAsMember(lina, loanId)
                .andExpect(redirectedUrl("/member/loans"))
                .andExpect(flash().attribute("message", "Renewed \"Java Basics\", now due " + TODAY.plusDays(14)));
        saveAndClear();

        assertThat(loan(loanId))
                .containsEntry("status", "ACTIVE")
                .containsEntry("due_date", Date.valueOf(TODAY.plusDays(14)))
                .containsEntry("renewal_count", 1)
                .containsEntry("last_renewed_by", lina.getUserAccount().getId())
                .hasEntrySatisfying("last_renewed_at", time -> assertThat(time).isNotNull());
    }

    @Test
    void r7LibrarianRenewsAnOverdueLoan() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY.minusDays(3));
        loanService.markOverdueLoans();
        saveAndClear();

        renewAsLibrarian(lina, loanId)
                .andExpect(redirectedUrl("/librarian/members/" + lina.getId() + "/loans"))
                .andExpect(flash().attribute("message", containsString("now due " + TODAY.plusDays(14))));
        saveAndClear();

        assertThat(loan(loanId))
                .containsEntry("status", "ACTIVE")
                .containsEntry("last_renewed_by", librarian.getId());
    }

    @Test
    void r1ReturnedLoanIsRefused() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY);
        loanService.returnCopy("B-1", librarian.getId());
        saveAndClear();

        assertRefused(loanId, "Only an active or overdue loan can be renewed");
    }

    @Test
    void r2SuspendedMemberIsRefused() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY);
        jdbcTemplate.update("UPDATE member SET suspended = true, membership_expiry = ? WHERE id = ?",
                TODAY.minusDays(1), lina.getId());

        assertRefused(loanId, "Member is suspended");
    }

    @Test
    void r3ExpiredMemberIsRefused() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY);
        jdbcTemplate.update("UPDATE member SET membership_expiry = ? WHERE id = ?", TODAY.minusDays(1), lina.getId());

        assertRefused(loanId, "Membership expired on " + TODAY.minusDays(1));
    }

    @Test
    void r5ThirdRenewalIsRefused() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY);
        renewAsMember(lina, loanId).andExpect(flash().attributeExists("message"));
        renewAsLibrarian(lina, loanId).andExpect(flash().attributeExists("message"));
        saveAndClear();

        assertRefused(loanId, "Maximum renewals reached");
        assertThat(loan(loanId)).containsEntry("renewal_count", 2);
    }

    @Test
    void memberCannotRenewAnotherMembersLoan() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY);

        renewAsMember(omar, loanId).andExpect(status().isForbidden());
        saveAndClear();

        assertThat(loan(loanId)).containsEntry("renewal_count", 0).containsEntry("due_date", Date.valueOf(TODAY));
    }

    @Test
    void unknownLoanIsNotFound() throws Exception {
        renewAsMember(lina, 999999L)
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Loan not found")));
    }

    @Test
    void bothLoanPagesShowTheButtonAndTheLibrarianAlsoSeesWhoRenewed() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY);
        renewAsLibrarian(lina, loanId);
        saveAndClear();

        mockMvc.perform(get("/member/loans").with(user(new LoginUser(lina.getUserAccount()))))
                .andExpect(content().string(containsString("/member/loans/" + loanId + "/renew")))
                .andExpect(content().string(not(containsString("last by"))));
        mockMvc.perform(get("/librarian/members/{id}/loans", lina.getId()).with(user(new LoginUser(librarian))))
                .andExpect(content().string(containsString("/librarian/loans/" + loanId + "/renew")))
                .andExpect(content().string(containsString("1, last by desk@library.test")));
    }

    // ---------- Helpers ----------

    /** @return the loan id */
    private Long lend(Member member, String barcode, LocalDate dueDate) {
        Long loanId = loanService.checkOut(member.getMemberNumber(), barcode, librarian.getId()).getId();
        saveAndClear();
        jdbcTemplate.update("UPDATE loan SET due_date = ? WHERE id = ?", dueDate, loanId);
        return loanId;
    }

    private ResultActions renewAsMember(Member member, Long loanId) throws Exception {
        return mockMvc.perform(post("/member/loans/{id}/renew", loanId).with(csrf())
                .with(user(new LoginUser(member.getUserAccount()))));
    }

    private ResultActions renewAsLibrarian(Member member, Long loanId) throws Exception {
        return mockMvc.perform(post("/librarian/loans/{id}/renew", loanId).with(csrf())
                .with(user(new LoginUser(librarian))).param("memberId", member.getId().toString()));
    }

    /** The reason is shown and the loan stays as it was. */
    private void assertRefused(Long loanId, String reason) throws Exception {
        Map<String, Object> before = loan(loanId);

        renewAsMember(lina, loanId)
                .andExpect(redirectedUrl("/member/loans"))
                .andExpect(flash().attribute("error", reason));
        saveAndClear();

        assertThat(loan(loanId)).isEqualTo(before);
    }

    private Map<String, Object> loan(Long loanId) {
        return jdbcTemplate.queryForMap("SELECT * FROM loan WHERE id = ?", loanId);
    }

    /** Sends the changes to the database and forgets the loaded objects, as between two requests. */
    private void saveAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
