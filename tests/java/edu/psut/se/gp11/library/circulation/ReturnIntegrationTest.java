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
import java.util.Map;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.TestcontainersConfiguration;
import edu.psut.se.gp11.library.catalog.CatalogService;
import edu.psut.se.gp11.library.catalog.CopyStatus;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.security.LoginUser;
import edu.psut.se.gp11.library.security.UserAccount;

/** Integration test: return, overdue and mark-lost pages, services and PostgreSQL together (FR-17 to FR-20, NFR-09). */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, BorrowingTestData.class})
@Transactional
class ReturnIntegrationTest {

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
    private Member omar;
    private Long titleId;

    @BeforeEach
    void createData() {
        librarian = testData.librarian();
        lina = testData.member("Lina Haddad", "lina@library.test");
        omar = testData.member("Omar Saleh", "omar@library.test");
        titleId = testData.title("9780306406157", "Java Basics", "B-1", "B-2", "B-3", "B-4");
        saveAndClear();
    }

    // ---------- Return (UC-15) ----------

    @Test
    void returnClosesTheLoanAndMakesTheCopyAvailable() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY.plusDays(14));

        returnCopy(" B-1 ")
                .andExpect(redirectedUrl("/librarian/return"))
                .andExpect(flash().attribute("message", "Returned \"Java Basics\" from Lina Haddad"));
        saveAndClear();

        assertThat(loan(loanId))
                .containsEntry("status", "RETURNED")
                .containsEntry("return_date", Date.valueOf(TODAY))
                .containsEntry("returned_by", librarian.getId())
                .hasEntrySatisfying("returned_at", time -> assertThat(time).isNotNull());
        assertThat(copyStatus("B-1")).isEqualTo("AVAILABLE");
    }

    /** The loans are still ACTIVE here: lateness must not depend on the daily check. */
    @ParameterizedTest
    @CsvSource({"0, ''", "1, ', 1 day late, fine 0.250 JOD'", "3, ', 3 days late, fine 0.750 JOD'"})
    void messageSaysHowLateTheCopyIs(int daysLate, String ending) throws Exception {
        lend(lina, "B-1", TODAY.minusDays(daysLate));

        returnCopy("B-1").andExpect(
                flash().attribute("message", "Returned \"Java Basics\" from Lina Haddad" + ending));
    }

    @Test
    void overdueLoanCanBeReturned() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY.minusDays(3));
        loanService.markOverdueLoans();
        saveAndClear();

        returnCopy("B-1").andExpect(status().is3xxRedirection());
        saveAndClear();

        assertThat(loan(loanId)).containsEntry("status", "RETURNED");
    }

    @Test
    void suspendedAndExpiredMemberCanReturn() throws Exception {
        lend(lina, "B-1", TODAY);
        jdbcTemplate.update("UPDATE member SET suspended = true, membership_expiry = ? WHERE id = ?",
                TODAY.minusDays(1), lina.getId());

        returnCopy("B-1").andExpect(status().is3xxRedirection());
    }

    @ParameterizedTest
    @CsvSource({"NO-SUCH, Copy not found", "B-2, This copy is not on loan"})
    void returnIsRefusedWithTheReasonAndKeepsTheBarcode(String barcode, String reason) throws Exception {
        returnCopy(barcode)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(reason)))
                .andExpect(content().string(containsString("value=\"" + barcode + "\"")));
    }

    @Test
    void returnWithoutBarcodeShowsMessage() throws Exception {
        returnCopy(" ").andExpect(content().string(containsString("Barcode is required")));
    }

    @Test
    void returnedCopyCanBeLentAgainAndSecondReturnClosesTheNewLoan() throws Exception {
        Long first = lend(lina, "B-1", TODAY);
        returnCopy("B-1");
        returnCopy("B-1").andExpect(content().string(containsString("This copy is not on loan")));
        saveAndClear();
        Long second = lend(omar, "B-1", TODAY);

        returnCopy("B-1").andExpect(flash().attribute("message", containsString("Omar Saleh")));
        saveAndClear();

        assertThat(loan(first)).containsEntry("status", "RETURNED");
        assertThat(loan(second)).containsEntry("status", "RETURNED");
    }

    // ---------- Overdue (UC-16, UC-17) ----------

    @Test
    void checkMarksOnlyLoansAfterTheirDueDateAndCanRunAgain() throws Exception {
        Long dueToday = lend(lina, "B-1", TODAY);
        Long dueYesterday = lend(lina, "B-2", TODAY.minusDays(1));
        Long returnedLate = lend(lina, "B-3", TODAY.minusDays(9));
        returnCopy("B-3");
        saveAndClear();

        checkNow("1 loan marked as overdue");
        assertThat(loan(dueToday)).containsEntry("status", "ACTIVE");
        assertThat(loan(dueYesterday)).containsEntry("status", "OVERDUE");
        assertThat(loan(returnedLate)).containsEntry("status", "RETURNED");

        checkNow("0 loans marked as overdue");
    }

    @Test
    void overdueListShowsTheLongestOverdueFirst() throws Exception {
        mockMvc.perform(asLibrarian(get("/librarian/overdue")))
                .andExpect(content().string(containsString("No overdue loans")));
        jdbcTemplate.update("UPDATE member SET phone = '0790000001' WHERE id = ?", omar.getId());
        lend(lina, "B-1", TODAY.minusDays(2));
        lend(omar, "B-2", TODAY.minusDays(7));
        lend(lina, "B-3", TODAY);
        lend(lina, "B-4", TODAY.minusDays(5));
        loanService.markOverdueLoans();
        returnCopy("B-4");
        saveAndClear();

        mockMvc.perform(asLibrarian(get("/librarian/overdue")))
                .andExpect(content().string(stringContainsInOrder(
                        "Omar Saleh (" + omar.getMemberNumber() + ")", "0790000001", "Java Basics", "B-2",
                        TODAY.minusDays(7).toString(), ">7<", "Mark as lost",
                        "Lina Haddad", "B-1", ">2<")))
                .andExpect(content().string(not(containsString("B-3"))))
                .andExpect(content().string(not(containsString("B-4"))));
    }

    // ---------- Mark lost (UC-18) ----------

    @Test
    void markLostClosesLoanAndCopyWithoutReturnDate() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY);

        markLost(loanId, lina.getId())
                .andExpect(redirectedUrl("/librarian/members/" + lina.getId() + "/loans"))
                .andExpect(flash().attribute("message", "\"Java Basics\" marked as lost, fine 10.000 JOD"));
        saveAndClear();

        assertThat(loan(loanId))
                .containsEntry("status", "LOST")
                .containsEntry("return_date", null)
                .containsEntry("returned_by", librarian.getId())
                .hasEntrySatisfying("returned_at", time -> assertThat(time).isNotNull());
        assertThat(copyStatus("B-1")).isEqualTo("LOST");
    }

    @Test
    void overdueLoanCanBeMarkedLostFromTheOverdueList() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY.minusDays(3));
        loanService.markOverdueLoans();
        saveAndClear();

        markLost(loanId, null).andExpect(redirectedUrl("/librarian/overdue"));
        saveAndClear();

        assertThat(loan(loanId)).containsEntry("status", "LOST");
    }

    @Test
    void oldPageCannotMarkTheNextMembersLoanAsLost() throws Exception {
        Long oldLoan = lend(lina, "B-1", TODAY);
        returnCopy("B-1");
        saveAndClear();
        markLost(oldLoan, null).andExpect(flash().attribute("error", "This loan is already closed"));
        Long newLoan = lend(omar, "B-1", TODAY);

        markLost(oldLoan, null).andExpect(flash().attribute("error", "This loan is already closed"));
        saveAndClear();

        assertThat(loan(oldLoan)).containsEntry("status", "RETURNED");
        assertThat(loan(newLoan)).containsEntry("status", "ACTIVE");
        assertThat(copyStatus("B-1")).isEqualTo("ON_LOAN");
    }

    @Test
    void unknownLoanIsNotFound() throws Exception {
        markLost(999999L, null)
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Loan not found")));
    }

    @Test
    void foundCopyBecomesAvailableButTheLoanStaysLost() {
        Long loanId = lend(lina, "B-1", TODAY);
        Long copyId = loanService.markLost(loanId, librarian.getId()).getCopy().getId();

        catalogService.changeCopyStatus(titleId, copyId, CopyStatus.AVAILABLE);
        saveAndClear();

        assertThat(loan(loanId)).containsEntry("status", "LOST");
        assertThat(copyStatus("B-1")).isEqualTo("AVAILABLE");
    }

    @Test
    void onlyTheLibrarianSeesTheLostButton() throws Exception {
        Long loanId = lend(lina, "B-1", TODAY);

        mockMvc.perform(asLibrarian(get("/librarian/members/{id}/loans", lina.getId())))
                .andExpect(content().string(containsString("/librarian/loans/" + loanId + "/lost")))
                .andExpect(content().string(containsString("name=\"memberId\" value=\"" + lina.getId() + "\"")));
        mockMvc.perform(get("/member/loans").with(user(new LoginUser(lina.getUserAccount()))))
                .andExpect(content().string(containsString("B-1")))
                .andExpect(content().string(not(containsString("Mark as lost"))));
    }

    // ---------- Helpers ----------

    /** @return the loan id */
    private Long lend(Member member, String barcode, LocalDate dueDate) {
        Long loanId = loanService.checkOut(member.getMemberNumber(), barcode, librarian.getId()).getId();
        saveAndClear();
        jdbcTemplate.update("UPDATE loan SET due_date = ? WHERE id = ?", dueDate, loanId);
        return loanId;
    }

    private ResultActions returnCopy(String barcode) throws Exception {
        return mockMvc.perform(asLibrarian(post("/librarian/return")).param("barcode", barcode));
    }

    private void checkNow(String message) throws Exception {
        mockMvc.perform(asLibrarian(post("/librarian/overdue/check")))
                .andExpect(redirectedUrl("/librarian/overdue"))
                .andExpect(flash().attribute("message", message));
    }

    private ResultActions markLost(Long loanId, Long memberId) throws Exception {
        MockHttpServletRequestBuilder request = asLibrarian(post("/librarian/loans/{id}/lost", loanId));
        return mockMvc.perform(memberId == null ? request : request.param("memberId", memberId.toString()));
    }

    private MockHttpServletRequestBuilder asLibrarian(MockHttpServletRequestBuilder request) {
        return request.with(csrf()).with(user(new LoginUser(librarian)));
    }

    private Map<String, Object> loan(Long loanId) {
        return jdbcTemplate.queryForMap("SELECT * FROM loan WHERE id = ?", loanId);
    }

    private String copyStatus(String barcode) {
        return jdbcTemplate.queryForObject("SELECT status FROM book_copy WHERE barcode = ?", String.class, barcode);
    }

    /** Sends the changes to the database and forgets the loaded objects, as between two requests. */
    private void saveAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
