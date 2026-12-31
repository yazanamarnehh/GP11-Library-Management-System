package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import edu.psut.se.gp11.library.TestcontainersConfiguration;
import edu.psut.se.gp11.library.catalog.CatalogService;
import edu.psut.se.gp11.library.catalog.CopyStatus;
import edu.psut.se.gp11.library.member.Member;

/**
 * Integration test: two people act at the same moment (NFR-03, BR-02). Each test keeps a checkout open, starts the
 * second action in another thread, waits until the database makes it wait, and only then finishes the checkout.
 * Not {@code @Transactional}: the second thread sees only saved data, so the test deletes its data itself.
 */
@SpringBootTest
@Import({TestcontainersConfiguration.class, BorrowingTestData.class})
class CheckoutConcurrencyTest {

    @Autowired
    private BorrowingTestData testData;
    @Autowired
    private LoanService loanService;
    @Autowired
    private CatalogService catalogService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private TransactionTemplate transactionTemplate;

    private final ExecutorService otherDesk = Executors.newSingleThreadExecutor();
    private Long librarianId;
    private Member lina;
    private Member omar;
    private Long titleId;

    @BeforeEach
    void createData() {
        librarianId = testData.librarian().getId();
        lina = testData.member("Lina", "lina@library.test");
        omar = testData.member("Omar", "omar@library.test");
        titleId = testData.title("9780306406157", "Java Basics", "B-1", "B-2", "B-3", "B-4", "B-5", "B-6");
    }

    @AfterEach
    void deleteData() throws InterruptedException {
        otherDesk.shutdown();
        otherDesk.awaitTermination(30, TimeUnit.SECONDS);
        jdbcTemplate.execute("""
                DELETE FROM loan;
                DELETE FROM book_copy;
                DELETE FROM title_author;
                DELETE FROM title;
                DELETE FROM author;
                DELETE FROM category;
                DELETE FROM member;
                DELETE FROM user_account;
                """);
    }

    @Test
    void sameCopyIsLentOnlyOnce() {
        assertRefusedDuringCheckout("B-1", () -> checkOut(omar, "B-1"), "Copy is not available for loan");

        assertThat(countLoans()).isEqualTo(1);
    }

    @Test
    void memberWithFourLoansGetsOnlyOneMore() {
        for (int i = 1; i <= 4; i++) {
            checkOut(lina, "B-" + i);
        }

        assertRefusedDuringCheckout("B-5", () -> checkOut(lina, "B-6"), "Member has 5 active loans");

        assertThat(countLoans()).isEqualTo(5);
    }

    @Test
    void copyStatusChangeCannotOverwriteOnLoan() {
        Long copyId = jdbcTemplate.queryForObject("SELECT id FROM book_copy WHERE barcode = 'B-1'", Long.class);

        assertRefusedDuringCheckout("B-1",
                () -> catalogService.changeCopyStatus(titleId, copyId, CopyStatus.DAMAGED), "Copy is on loan or on hold");

        assertThat(jdbcTemplate.queryForObject("SELECT status FROM book_copy WHERE barcode = 'B-1'", String.class))
                .isEqualTo("ON_LOAN");
    }

    @Test
    void titleCannotBeDeactivatedDuringCheckout() {
        assertRefusedDuringCheckout("B-1", () -> catalogService.deactivateTitle(titleId),
                "Title has copies on loan or on hold");
    }

    /** Lina borrows the copy; the second action starts before that checkout is saved. */
    private void assertRefusedDuringCheckout(String barcode, Runnable secondAction, String reason) {
        Future<?> second = transactionTemplate.execute(transaction -> {
            checkOut(lina, barcode);
            Future<?> started = otherDesk.submit(secondAction);
            waitUntilBlocked(started);
            return started;
        });

        assertThatThrownBy(() -> second.get(30, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class)
                .cause().hasMessage(reason);
    }

    /** pg_locks shows a request that is not granted while the second action waits for a locked row. */
    private void waitUntilBlocked(Future<?> action) {
        Instant end = Instant.now().plus(Duration.ofSeconds(20));
        while (jdbcTemplate.queryForObject("SELECT count(*) FROM pg_locks WHERE NOT granted", Integer.class) == 0) {
            assertThat(action.isDone()).as("the second action finished without waiting").isFalse();
            assertThat(Instant.now()).as("the second action never waited").isBefore(end);
            Thread.onSpinWait();
        }
    }

    private void checkOut(Member member, String barcode) {
        loanService.checkOut(member.getMemberNumber(), barcode, librarianId);
    }

    private int countLoans() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM loan", Integer.class);
    }
}
