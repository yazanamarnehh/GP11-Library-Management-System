package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.stringContainsInOrder;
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

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.TestcontainersConfiguration;
import edu.psut.se.gp11.library.catalog.CatalogService;
import edu.psut.se.gp11.library.catalog.CopyStatus;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.security.LoginUser;
import edu.psut.se.gp11.library.security.UserAccount;

/** Integration test: checkout and loan pages, services and PostgreSQL together (FR-13 to FR-16, NFR-09). */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, BorrowingTestData.class})
@Transactional
class BorrowingIntegrationTest {

    private static final LocalDate TODAY = LocalDate.now();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private BorrowingTestData testData;
    @Autowired
    private LoanService loanService;
    @Autowired
    private CatalogService catalogService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManager entityManager;

    private UserAccount librarian;
    private Member lina;
    private Long titleId;

    @BeforeEach
    void createData() {
        librarian = testData.librarian();
        lina = testData.member("Lina Haddad", "lina@library.test");
        titleId = testData.title("9780306406157", "Java Basics", "B-1", "B-2", "B-3", "B-4", "B-5", "B-6");
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void checkoutCreatesLoanAndSetsCopyOnLoan() throws Exception {
        checkOut(lina.getMemberNumber(), "B-1")
                .andExpect(flash().attribute("message",
                        "Checked out \"Java Basics\" to Lina Haddad, due " + TODAY.plusDays(14)))
                .andExpect(redirectedUrl("/librarian/checkout?memberNumber=" + lina.getMemberNumber()));
        entityManager.flush();

        assertThat(jdbcTemplate.queryForMap("SELECT * FROM loan"))
                .containsEntry("member_id", lina.getId())
                .containsEntry("status", "ACTIVE")
                .containsEntry("checkout_date", Date.valueOf(TODAY))
                .containsEntry("due_date", Date.valueOf(TODAY.plusDays(14)))
                .containsEntry("checked_out_by", librarian.getId())
                .hasEntrySatisfying("checked_out_at", time -> assertThat(time).isNotNull());
        assertThat(copyStatus("B-1")).isEqualTo("ON_LOAN");
    }

    @Test
    void memberNumberMayBeLowerCaseWithSpaces() throws Exception {
        checkOut("  " + lina.getMemberNumber().toLowerCase() + " ", " B-1 ").andExpect(status().is3xxRedirection());
    }

    @Test
    void formKeepsTheMemberNumberForTheNextBook() throws Exception {
        mockMvc.perform(get("/librarian/checkout").param("memberNumber", "M-000042").with(asLibrarian()))
                .andExpect(content().string(containsString("value=\"M-000042\"")));
    }

    @Test
    void missingValuesShowMessages() throws Exception {
        checkOut(" ", "")
                .andExpect(content().string(containsString("Member number is required")))
                .andExpect(content().string(containsString("Barcode is required")));
    }

    @Test
    void unknownMemberAndCopyAreRefused() throws Exception {
        refused("M-999999", "B-1", "Member not found");
        refused(lina.getMemberNumber(), "NO-SUCH", "Copy not found");
    }

    @Test
    void suspendedMemberIsRefused() throws Exception {
        jdbcTemplate.update("UPDATE member SET suspended = true WHERE id = ?", lina.getId());

        refused(lina.getMemberNumber(), "B-1", "Member is suspended");
    }

    @Test
    void memberIsRefusedOnlyAfterTheExpiryDate() throws Exception {
        LocalDate yesterday = TODAY.minusDays(1);
        jdbcTemplate.update("UPDATE member SET membership_expiry = ? WHERE id = ?", yesterday, lina.getId());
        refused(lina.getMemberNumber(), "B-1", "Membership expired on " + yesterday);

        entityManager.clear();
        jdbcTemplate.update("UPDATE member SET membership_expiry = ? WHERE id = ?", TODAY, lina.getId());
        checkOut(lina.getMemberNumber(), "B-1").andExpect(status().is3xxRedirection());
    }

    @Test
    void sixthLoanIsRefusedAndOverdueLoansCount() throws Exception {
        for (int i = 1; i <= 5; i++) {
            checkOut(lina.getMemberNumber(), "B-" + i).andExpect(status().is3xxRedirection());
        }
        entityManager.flush();
        jdbcTemplate.update("UPDATE loan SET status = 'OVERDUE' WHERE id = (SELECT min(id) FROM loan)");
        refused(lina.getMemberNumber(), "B-6", "Member has 5 active loans");

        jdbcTemplate.update("UPDATE loan SET status = 'RETURNED' WHERE id = (SELECT min(id) FROM loan)");
        checkOut(lina.getMemberNumber(), "B-6").andExpect(status().is3xxRedirection());
    }

    @Test
    void changedPolicyWorksWithoutRestart() throws Exception {
        jdbcTemplate.update("UPDATE lending_policy SET loan_period_days = 21 WHERE id = 1");

        checkOut(lina.getMemberNumber(), "B-1")
                .andExpect(flash().attribute("message", containsString("due " + TODAY.plusDays(21))));
    }

    @ParameterizedTest
    @EnumSource(value = CopyStatus.class, names = "AVAILABLE", mode = EnumSource.Mode.EXCLUDE)
    void copyThatIsNotAvailableIsRefused(CopyStatus status) throws Exception {
        jdbcTemplate.update("UPDATE book_copy SET status = ? WHERE barcode = 'B-1'", status.name());

        refused(lina.getMemberNumber(), "B-1", status == CopyStatus.ON_HOLD
                ? "Copy is on hold for another member" : "Copy is not available for loan");
        assertThat(copyStatus("B-1")).isEqualTo(status.name());
    }

    @Test
    void copyOfDeactivatedTitleIsRefused() throws Exception {
        catalogService.deactivateTitle(titleId);
        entityManager.flush();

        refused(lina.getMemberNumber(), "B-1", "This title is deactivated");
    }

    @Test
    void memberSeesOnlyOwnActiveLoansWithDaysRemaining() throws Exception {
        Member omar = testData.member("Omar", "omar@library.test");
        for (int i = 1; i <= 5; i++) {
            loanService.checkOut(lina.getMemberNumber(), "B-" + i, librarian.getId());
        }
        loanService.checkOut(omar.getMemberNumber(), "B-6", librarian.getId());
        entityManager.flush();
        setDueDate("B-1", TODAY.plusDays(1));
        setDueDate("B-2", TODAY);
        setDueDate("B-3", TODAY.minusDays(3));
        jdbcTemplate.update("""
                UPDATE loan SET status = 'RETURNED'
                 WHERE copy_id = (SELECT id FROM book_copy WHERE barcode = 'B-5')""");
        entityManager.clear();

        mockMvc.perform(get("/member/loans").with(user(new LoginUser(lina.getUserAccount()))))
                .andExpect(status().isOk())
                .andExpect(content().string(stringContainsInOrder(
                        "B-3", "3 days overdue", "B-2", "Due today", "B-1", "1 day<", "B-4", "14 days")))
                .andExpect(content().string(not(containsString("B-5"))))
                .andExpect(content().string(not(containsString("B-6"))))
                .andExpect(content().string(not(containsString("desk@library.test"))));
    }

    @Test
    void librarianSeesMemberLoansAndWhoLentThem() throws Exception {
        mockMvc.perform(get("/librarian/members/{id}/loans", lina.getId()).with(asLibrarian()))
                .andExpect(content().string(containsString("This member has no books on loan")));
        loanService.checkOut(lina.getMemberNumber(), "B-1", librarian.getId());
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/librarian/members/{id}/loans", lina.getId()).with(asLibrarian()))
                .andExpect(content().string(containsString("Loans of Lina Haddad")))
                .andExpect(content().string(containsString("B-1")))
                .andExpect(content().string(containsString("desk@library.test, " + TODAY)));
        mockMvc.perform(get("/librarian/members/999999/loans").with(asLibrarian()))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Member not found")));
    }

    @Test
    void memberWithoutLoansSeesMessage() throws Exception {
        mockMvc.perform(get("/member/loans").with(user(new LoginUser(lina.getUserAccount()))))
                .andExpect(content().string(containsString("You have no books on loan")))
                .andExpect(content().string(containsString("My loans")));
    }

    private ResultActions checkOut(String memberNumber, String barcode) throws Exception {
        return mockMvc.perform(post("/librarian/checkout").with(csrf()).with(asLibrarian())
                .param("memberNumber", memberNumber).param("barcode", barcode));
    }

    /** The page shows the reason and keeps the entered barcode, and no loan is added. */
    private void refused(String memberNumber, String barcode, String reason) throws Exception {
        entityManager.flush();
        entityManager.clear();
        int loansBefore = countLoans();

        checkOut(memberNumber, barcode)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(reason)))
                .andExpect(content().string(containsString("value=\"" + barcode + "\"")));

        entityManager.flush();
        assertThat(countLoans()).isEqualTo(loansBefore);
    }

    private RequestPostProcessor asLibrarian() {
        return user(new LoginUser(librarian));
    }

    private int countLoans() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM loan", Integer.class);
    }

    private String copyStatus(String barcode) {
        return jdbcTemplate.queryForObject("SELECT status FROM book_copy WHERE barcode = ?", String.class, barcode);
    }

    private void setDueDate(String barcode, LocalDate dueDate) {
        jdbcTemplate.update("UPDATE loan SET due_date = ? WHERE copy_id = (SELECT id FROM book_copy WHERE barcode = ?)",
                dueDate, barcode);
    }
}
