package edu.psut.se.gp11.library.reservation;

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

import java.time.LocalDate;
import java.time.LocalDateTime;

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
import edu.psut.se.gp11.library.circulation.BorrowingTestData;
import edu.psut.se.gp11.library.circulation.LoanService;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.security.LoginUser;
import edu.psut.se.gp11.library.security.UserAccount;

/** Integration test: reservation pages, checkout, return, renewal and PostgreSQL together (FR-22 to FR-26, BR-03). */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, BorrowingTestData.class})
@Transactional
class ReservationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private BorrowingTestData testData;
    @Autowired
    private LoanService loanService;
    @Autowired
    private HoldExpiryScheduler holdExpiryScheduler;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManager entityManager;

    private UserAccount librarian;
    private Member lina;
    private Member omar;
    private Member sara;
    private Long titleId;

    /** Lina has the only copy. */
    @BeforeEach
    void lendTheOnlyCopy() {
        librarian = testData.librarian();
        lina = testData.member("Lina Haddad", "lina@library.test");
        omar = testData.member("Omar Saleh", "omar@library.test");
        sara = testData.member("Sara Nasser", "sara@library.test");
        titleId = testData.title("9780306406157", "Java Basics", "B-1");
        checkOut(lina, "B-1");
    }

    // ---------- Reserve (FR-22, BR-07, BR-09) ----------

    @Test
    void membersWaitInTheOrderInWhichTheyReserved() throws Exception {
        reserve(omar).andExpect(redirectedUrl("/member/reservations"))
                .andExpect(flash().attribute("message", "Reserved \"Java Basics\""));
        reserve(sara);

        showReservations(omar).andExpect(content().string(containsString("Waiting, number 1 in the queue")));
        showReservations(sara).andExpect(content().string(containsString("Waiting, number 2 in the queue")));
    }

    @Test
    void titleCannotBeReservedTwice() throws Exception {
        reserve(omar);

        assertRefused(reserve(omar), "You have already reserved this title");
    }

    @Test
    void borrowerCannotReserveTheSameTitle() throws Exception {
        assertRefused(reserve(lina), "You have this title on loan");
    }

    @Test
    void titleWithAnAvailableCopyCannotBeReserved() throws Exception {
        returnCopy();

        assertRefused(reserve(omar), "A copy of this title is available, so it cannot be reserved");
    }

    @Test
    void fourthReservationIsRefused() throws Exception {
        for (String isbn : new String[] {"9780132350884", "9780134685991", "9780201633610"}) {
            reserve(omar, testData.title(isbn, "Title " + isbn));
        }

        assertRefused(reserve(omar), "You already have 3 active reservations");
    }

    @Test
    void suspendedMemberCannotReserve() throws Exception {
        jdbcTemplate.update("UPDATE member SET suspended = true WHERE id = ?", omar.getId());

        assertRefused(reserve(omar), "Member is suspended");
    }

    @Test
    void unknownTitleIsNotFound() throws Exception {
        reserve(omar, 0L).andExpect(status().isNotFound());
    }

    @Test
    void reserveButtonIsShownToMembersOnlyWhenNoCopyIsAvailable() throws Exception {
        String button = "/member/titles/" + titleId + "/reserve";
        showTitle(omar).andExpect(content().string(containsString(button)));
        mockMvc.perform(get("/catalog/titles/" + titleId)).andExpect(content().string(not(containsString(button))));

        returnCopy();

        showTitle(omar).andExpect(content().string(not(containsString(button))));
    }

    // ---------- Hold and collect (FR-23, FR-26) ----------

    @Test
    void returnedCopyIsHeldForTheFirstMember() throws Exception {
        reserve(omar);
        reserve(sara);

        returnCopy().andExpect(flash().attribute("message", "Returned \"Java Basics\" from Lina Haddad. Keep it for "
                + "Omar Saleh (" + omar.getMemberNumber() + ") until " + LocalDate.now().plusDays(3)));

        assertThat(copyStatus()).isEqualTo("ON_HOLD");
        assertThat(reservationStatus(omar)).isEqualTo("READY");
        assertThat(reservationStatus(sara)).isEqualTo("WAITING");
        showReservations(omar).andExpect(content().string(containsString("Ready to collect until")));
    }

    @Test
    void onlyTheMemberOfTheHoldCanBorrowTheCopy() throws Exception {
        reserve(omar);
        returnCopy();

        checkOutOnPage(sara).andExpect(content().string(containsString("Copy is on hold for another member")));
        assertThat(reservationStatus(omar)).isEqualTo("READY");

        checkOutOnPage(omar).andExpect(status().is3xxRedirection());
        assertThat(copyStatus()).isEqualTo("ON_LOAN");
        assertThat(reservationStatus(omar)).isEqualTo("FULFILLED");
    }

    // ---------- Expiry (FR-24, BR-06) ----------

    @Test
    void expiredHoldGoesToTheNextMemberAndThenBackToTheShelf() throws Exception {
        reserve(omar);
        reserve(sara);
        returnCopy();

        endHolds();
        assertThat(reservationStatus(omar)).isEqualTo("EXPIRED");
        assertThat(reservationStatus(sara)).isEqualTo("READY");
        assertThat(copyStatus()).isEqualTo("ON_HOLD");

        endHolds();
        assertThat(reservationStatus(sara)).isEqualTo("EXPIRED");
        assertThat(copyStatus()).isEqualTo("AVAILABLE");
    }

    @Test
    void holdStaysUntilItsLastDay() throws Exception {
        reserve(omar);
        returnCopy();

        holdExpiryScheduler.expireHolds();
        saveAndClear();

        assertThat(reservationStatus(omar)).isEqualTo("READY");
    }

    // ---------- Cancel (FR-25, NFR-01) ----------

    @Test
    void cancellingAReadyReservationHoldsTheCopyForTheNextMember() throws Exception {
        reserve(omar);
        reserve(sara);
        returnCopy();

        cancel(omar, reservationId(omar)).andExpect(flash().attribute("message", "Reservation cancelled"));

        assertThat(reservationStatus(omar)).isEqualTo("CANCELLED");
        assertThat(reservationStatus(sara)).isEqualTo("READY");
        assertThat(copyStatus()).isEqualTo("ON_HOLD");
    }

    @Test
    void cancellingAWaitingReservationMovesTheQueue() throws Exception {
        reserve(omar);
        reserve(sara);

        cancel(omar, reservationId(omar));

        showReservations(sara).andExpect(content().string(containsString("Waiting, number 1 in the queue")));
        showReservations(omar).andExpect(content().string(containsString("You have no active reservations")));
        assertThat(copyStatus()).isEqualTo("ON_LOAN");
    }

    @Test
    void memberCannotCancelTheReservationOfAnotherMember() throws Exception {
        reserve(omar);

        cancel(sara, reservationId(omar)).andExpect(status().isForbidden());

        assertThat(reservationStatus(omar)).isEqualTo("WAITING");
    }

    @Test
    void closedOrUnknownReservationCannotBeCancelled() throws Exception {
        reserve(omar);
        Long id = reservationId(omar);
        cancel(omar, id);

        cancel(omar, id).andExpect(flash().attribute("error", "This reservation is already closed"));
        cancel(omar, 0L).andExpect(status().isNotFound());
    }

    // ---------- Renewal (BR-03) ----------

    @Test
    void loanCannotBeRenewedWhileAnotherMemberIsWaiting() throws Exception {
        reserve(omar);
        Long loanId = jdbcTemplate.queryForObject("SELECT id FROM loan", Long.class);

        mockMvc.perform(post("/member/loans/" + loanId + "/renew").with(csrf()).with(user(login(lina))))
                .andExpect(flash().attribute("error", "Another member is waiting for this title"));
    }

    // ---------- Helpers ----------

    private ResultActions reserve(Member member) throws Exception {
        return reserve(member, titleId);
    }

    private ResultActions reserve(Member member, Long title) throws Exception {
        saveAndClear();
        ResultActions result = mockMvc.perform(
                post("/member/titles/" + title + "/reserve").with(csrf()).with(user(login(member))));
        saveAndClear();
        return result;
    }

    private void assertRefused(ResultActions result, String reason) throws Exception {
        result.andExpect(redirectedUrl("/catalog/titles/" + titleId)).andExpect(flash().attribute("error", reason));
    }

    private ResultActions cancel(Member member, Long reservationId) throws Exception {
        ResultActions result = mockMvc.perform(post("/member/reservations/" + reservationId + "/cancel")
                .with(csrf()).with(user(login(member))));
        saveAndClear();
        return result;
    }

    private ResultActions returnCopy() throws Exception {
        saveAndClear();
        ResultActions result = mockMvc.perform(post("/librarian/return").param("barcode", "B-1")
                .with(csrf()).with(user(new LoginUser(librarian))));
        saveAndClear();
        return result;
    }

    private ResultActions checkOutOnPage(Member member) throws Exception {
        ResultActions result = mockMvc.perform(post("/librarian/checkout")
                .param("memberNumber", member.getMemberNumber()).param("barcode", "B-1")
                .with(csrf()).with(user(new LoginUser(librarian))));
        saveAndClear();
        return result;
    }

    private void checkOut(Member member, String barcode) {
        saveAndClear();
        loanService.checkOut(member.getMemberNumber(), barcode, librarian.getId());
        saveAndClear();
    }

    private void endHolds() {
        jdbcTemplate.update("UPDATE reservation SET hold_expires_at = ? WHERE status = 'READY'",
                LocalDateTime.now().minusMinutes(1));
        holdExpiryScheduler.expireHolds();
        saveAndClear();
    }

    private ResultActions showReservations(Member member) throws Exception {
        return mockMvc.perform(get("/member/reservations").with(user(login(member))));
    }

    private ResultActions showTitle(Member member) throws Exception {
        return mockMvc.perform(get("/catalog/titles/" + titleId).with(user(login(member))));
    }

    private static LoginUser login(Member member) {
        return new LoginUser(member.getUserAccount());
    }

    private Long reservationId(Member member) {
        return jdbcTemplate.queryForObject("SELECT id FROM reservation WHERE member_id = ?", Long.class,
                member.getId());
    }

    private String reservationStatus(Member member) {
        return jdbcTemplate.queryForObject("SELECT status FROM reservation WHERE member_id = ?", String.class,
                member.getId());
    }

    private String copyStatus() {
        return jdbcTemplate.queryForObject("SELECT status FROM book_copy WHERE barcode = 'B-1'", String.class);
    }

    private void saveAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
