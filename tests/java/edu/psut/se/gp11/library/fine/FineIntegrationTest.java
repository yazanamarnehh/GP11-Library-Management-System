package edu.psut.se.gp11.library.fine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

import java.math.BigDecimal;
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
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.TestcontainersConfiguration;
import edu.psut.se.gp11.library.catalog.CatalogService;
import edu.psut.se.gp11.library.circulation.LoanRuleException;
import edu.psut.se.gp11.library.circulation.LoanService;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.member.MemberService;
import edu.psut.se.gp11.library.security.LoginUser;
import edu.psut.se.gp11.library.security.Role;
import edu.psut.se.gp11.library.security.UserAccount;
import edu.psut.se.gp11.library.security.UserAccountService;

/** Integration test: fines from returns and lost copies, payments, waivers and the block (FR-27 to FR-30, BR-05). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class FineIntegrationTest {

    private static final LocalDate TODAY = LocalDate.now();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CatalogService catalogService;
    @Autowired
    private MemberService memberService;
    @Autowired
    private UserAccountService userAccountService;
    @Autowired
    private LoanService loanService;
    @Autowired
    private FineService fineService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManager entityManager;

    private UserAccount librarian;
    private Member lina;
    private Member omar;

    @BeforeEach
    void createData() {
        librarian = userAccountService.createAccount("desk@library.test", Role.LIBRARIAN).account();
        lina = FineTestData.member(memberService, "Lina Haddad", "lina@library.test");
        omar = FineTestData.member(memberService, "Omar Saleh", "omar@library.test");
        FineTestData.title(catalogService, "B-1", "B-2", "B-3");
        saveAndClear();
    }

    @ParameterizedTest
    @CsvSource({"1, 0.250", "8, 2.000", "100, 10.000"})
    void lateReturnCreatesAFineUpToTheReplacementPrice(int daysLate, BigDecimal amount) {
        Long loanId = lend(lina, "B-1", TODAY.minusDays(daysLate));

        returnCopy("B-1");

        assertThat(fine(loanId))
                .containsEntry("fine_type", "OVERDUE")
                .containsEntry("amount", amount)
                .containsEntry("status", "UNPAID")
                .containsEntry("member_id", lina.getId())
                .containsEntry("created_by", librarian.getId());
    }

    @Test
    void returnOnTheDueDateCreatesNoFine() {
        lend(lina, "B-1", TODAY);

        returnCopy("B-1");

        assertThat(countFines()).isZero();
    }

    @Test
    void lostCopyIsChargedThePriceWithoutLateDays() {
        Long loanId = lend(lina, "B-1", TODAY.minusDays(8));

        loanService.markLost(loanId, librarian.getId());
        saveAndClear();

        assertThat(fine(loanId))
                .containsEntry("fine_type", "LOST")
                .containsEntry("amount", new BigDecimal("10.000"));
        assertThat(countFines()).isEqualTo(1);
    }

    @Test
    void lostCopyWithAPriceOfZeroCreatesNoFine() {
        jdbcTemplate.update("UPDATE title SET replacement_price = 0");
        Long loanId = lend(lina, "B-1", TODAY);

        loanService.markLost(loanId, librarian.getId());
        saveAndClear();

        assertThat(countFines()).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT status FROM loan WHERE id = ?", String.class, loanId))
                .isEqualTo("LOST");
    }

    @Test
    void librarianRecordsPartAndFullPayment() throws Exception {
        Long fineId = lateFine(lina, "B-1", 8);

        pay(fineId, "0.5")
                .andExpect(redirectedUrl("/librarian/members/" + lina.getId() + "/fines"))
                .andExpect(flash().attribute("message", "Payment recorded"));
        saveAndClear();
        assertThat(fineService.getOutstandingTotal(lina.getId())).isEqualTo(new BigDecimal("1.500"));

        pay(fineId, "1.500");
        saveAndClear();
        assertThat(fineService.getOutstandingTotal(lina.getId())).isEqualTo(new BigDecimal("0.000"));
        assertThat(jdbcTemplate.queryForObject("SELECT status FROM fine", String.class)).isEqualTo("PAID");
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM payment WHERE recorded_by = ?", Integer.class,
                librarian.getId())).isEqualTo(2);
    }

    @ParameterizedTest
    @CsvSource({"''", "abc", "0", "2.001"})
    void wrongAmountIsRefused(String amount) throws Exception {
        Long fineId = lateFine(lina, "B-1", 8);

        pay(fineId, amount).andExpect(flash().attribute("error", "Invalid amount"));
    }

    @Test
    void librarianWaivesAFineWithAReason() throws Exception {
        Long fineId = lateFine(lina, "B-1", 8);

        waive(fineId, " ").andExpect(flash().attribute("error", "A waiver needs a reason"));
        waive(fineId, "Book found").andExpect(flash().attribute("message", "Fine waived"));
        saveAndClear();

        assertThat(jdbcTemplate.queryForMap("SELECT * FROM fine"))
                .containsEntry("status", "WAIVED")
                .containsEntry("waive_reason", "Book found")
                .containsEntry("waived_by", librarian.getId());
        assertThat(fineService.getOutstandingTotal(lina.getId())).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void unknownFineIsNotFound() throws Exception {
        pay(999999L, "1").andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Fine not found")));
    }

    /** R4 of the renewal decision table, and the same rule at checkout (BR-05). */
    @Test
    void fineAboveTheLimitBlocksRenewalAndCheckout() {
        Long renewable = lend(lina, "B-2", TODAY);
        lateFine(lina, "B-1", 21); // 5.250 JOD

        String reason = "Unpaid fines of 5.250 JOD are above the limit of 5.000 JOD";
        assertThatThrownBy(() -> loanService.renewLoan(renewable, librarian.getId()))
                .isInstanceOf(LoanRuleException.class).hasMessage(reason);
        assertThatThrownBy(
                        () -> loanService.checkOut(lina.getMemberNumber(), "B-3", librarian.getId()))
                .isInstanceOf(LoanRuleException.class).hasMessage(reason);
    }

    @Test
    void memberSeesOnlyTheirOwnFines() throws Exception {
        lateFine(lina, "B-1", 8);

        myFines(lina).andExpect(content().string(containsString("Outstanding balance: 2.000 JOD")))
                .andExpect(content().string(containsString("B-1")))
                .andExpect(content().string(not(containsString("desk@library.test"))))
                .andExpect(content().string(not(containsString("Record payment"))));
        myFines(omar).andExpect(content().string(containsString("You have no fines")))
                .andExpect(content().string(containsString("Outstanding balance: 0.000 JOD")));
    }

    @Test
    void librarianPageShowsPaymentsAndTheForms() throws Exception {
        Long fineId = lateFine(lina, "B-1", 8);
        pay(fineId, "0.5");
        saveAndClear();

        mockMvc.perform(get("/librarian/members/{id}/fines", lina.getId()).with(user(new LoginUser(librarian))))
                .andExpect(content().string(containsString("Outstanding balance: 1.500 JOD")))
                .andExpect(content().string(containsString("0.500 (desk@library.test)")))
                .andExpect(content().string(containsString("/librarian/fines/" + fineId + "/payments")))
                .andExpect(content().string(containsString("/librarian/fines/" + fineId + "/waive")));
    }

    /** The fine is loaded together with its payments: that must not list or count it once per payment. */
    @Test
    void severalPaymentsDoNotRepeatTheFineOrChangeTheBalance() throws Exception {
        Long fineId = lateFine(lina, "B-1", 8);
        pay(fineId, "0.5");
        pay(fineId, "0.25");
        saveAndClear();

        assertThat(fineService.getFines(lina.getId())).hasSize(1);
        myFines(lina).andExpect(content().string(containsString("Outstanding balance: 1.250 JOD")));
    }

    // ---------- Helpers ----------

    /** @return the loan id */
    private Long lend(Member member, String barcode, LocalDate dueDate) {
        Long loanId = loanService.checkOut(member.getMemberNumber(), barcode, librarian.getId()).getId();
        saveAndClear();
        jdbcTemplate.update("UPDATE loan SET due_date = ? WHERE id = ?", dueDate, loanId);
        return loanId;
    }

    private void returnCopy(String barcode) {
        loanService.returnCopy(barcode, librarian.getId());
        saveAndClear();
    }

    /** @return the id of the fine for returning the copy late */
    private Long lateFine(Member member, String barcode, int daysLate) {
        Long loanId = lend(member, barcode, TODAY.minusDays(daysLate));
        returnCopy(barcode);
        return (Long) fine(loanId).get("id");
    }

    private ResultActions pay(Long fineId, String amount) throws Exception {
        return mockMvc.perform(post("/librarian/fines/{id}/payments", fineId).with(csrf())
                .with(user(new LoginUser(librarian)))
                .param("memberId", lina.getId().toString()).param("amount", amount));
    }

    private ResultActions waive(Long fineId, String reason) throws Exception {
        return mockMvc.perform(post("/librarian/fines/{id}/waive", fineId).with(csrf())
                .with(user(new LoginUser(librarian)))
                .param("memberId", lina.getId().toString()).param("reason", reason));
    }

    private ResultActions myFines(Member member) throws Exception {
        return mockMvc.perform(get("/member/fines").with(user(new LoginUser(member.getUserAccount()))));
    }

    private Map<String, Object> fine(Long loanId) {
        return jdbcTemplate.queryForMap("SELECT * FROM fine WHERE loan_id = ?", loanId);
    }

    private int countFines() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM fine", Integer.class);
    }

    private void saveAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
