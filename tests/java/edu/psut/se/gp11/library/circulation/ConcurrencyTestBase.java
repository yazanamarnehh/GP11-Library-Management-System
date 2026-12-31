package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import edu.psut.se.gp11.library.TestcontainersConfiguration;
import edu.psut.se.gp11.library.catalog.CatalogService;
import edu.psut.se.gp11.library.member.Member;

/**
 * Shared by the tests in which two people act at the same moment (NFR-03). A test keeps the first action open,
 * starts the second one in another thread, waits until the database makes it wait, and only then finishes the first.
 * Not {@code @Transactional}: the second thread sees only saved data, so the test deletes its data itself.
 */
@SpringBootTest
@Import({TestcontainersConfiguration.class, BorrowingTestData.class})
abstract class ConcurrencyTestBase {

    @Autowired
    BorrowingTestData testData;
    @Autowired
    LoanService loanService;
    @Autowired
    CatalogService catalogService;
    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private EntityManager entityManager;

    private final ExecutorService otherDesk = Executors.newSingleThreadExecutor();
    Long librarianId;
    Member lina;
    Member omar;
    Long titleId;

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
                DELETE FROM payment;
                DELETE FROM fine;
                DELETE FROM reservation;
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

    /** Starts the second action before the first one is saved, and returns its result. */
    <T> Future<T> startDuring(Runnable firstAction, Callable<T> secondAction) {
        return transactionTemplate.execute(transaction -> {
            firstAction.run();
            entityManager.flush();
            Future<T> second = otherDesk.submit(secondAction);
            waitUntilBlocked(second);
            return second;
        });
    }

    void assertRefused(Future<?> action, String reason) {
        assertThatThrownBy(() -> action.get(30, TimeUnit.SECONDS))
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

    Loan checkOut(Member member, String barcode) {
        return loanService.checkOut(member.getMemberNumber(), barcode, librarianId);
    }

    int countLoans() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM loan", Integer.class);
    }

    String copyStatus(String barcode) {
        return jdbcTemplate.queryForObject("SELECT status FROM book_copy WHERE barcode = ?", String.class, barcode);
    }
}
