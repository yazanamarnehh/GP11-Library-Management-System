package edu.psut.se.gp11.library.fine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import edu.psut.se.gp11.library.TestcontainersConfiguration;
import edu.psut.se.gp11.library.catalog.CatalogService;
import edu.psut.se.gp11.library.circulation.LoanService;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.member.MemberService;
import edu.psut.se.gp11.library.security.Role;
import edu.psut.se.gp11.library.security.UserAccountService;

/**
 * Integration test: a second payment starts while the first one is not saved yet (FR-29, NFR-03). Not
 * {@code @Transactional}: the second thread sees only saved data, so the test deletes its data itself.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FineConcurrencyTest {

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
    private TransactionTemplate transactionTemplate;

    private final ExecutorService otherDesk = Executors.newSingleThreadExecutor();

    @AfterEach
    void deleteData() throws InterruptedException {
        otherDesk.shutdown();
        otherDesk.awaitTermination(30, TimeUnit.SECONDS);
        jdbcTemplate.execute("""
                DELETE FROM payment;
                DELETE FROM fine;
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
    void twoPaymentsCannotPayMoreThanIsOwed() {
        Long librarianId = userAccountService.createAccount("desk@library.test", Role.LIBRARIAN).account().getId();
        Member lina = FineTestData.member(memberService, "Lina", "lina@library.test");
        FineTestData.title(catalogService, "B-1");
        Long loanId = loanService.checkOut(lina.getMemberNumber(), "B-1", librarianId).getId();
        loanService.markLost(loanId, librarianId); // 10 JOD
        Long fineId = fineService.getFineOfLoan(loanId).orElseThrow().getId();

        Future<?> second = transactionTemplate.execute(transaction -> {
            fineService.recordPayment(fineId, new BigDecimal("7"), librarianId);
            Future<?> other = otherDesk.submit(
                    () -> fineService.recordPayment(fineId, new BigDecimal("7"), librarianId));
            waitUntilBlocked(other);
            return other;
        });

        assertThatThrownBy(() -> second.get(30, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class)
                .cause().hasMessage("Invalid amount");
        assertThat(fineService.getOutstandingTotal(lina.getId())).isEqualTo(new BigDecimal("3.000"));
    }

    /** pg_locks shows a request that is not granted while the second payment waits for the locked fine. */
    private void waitUntilBlocked(Future<?> action) {
        Instant end = Instant.now().plus(Duration.ofSeconds(20));
        while (jdbcTemplate.queryForObject("SELECT count(*) FROM pg_locks WHERE NOT granted", Integer.class) == 0) {
            assertThat(action.isDone()).as("the second payment finished without waiting").isFalse();
            assertThat(Instant.now()).as("the second payment never waited").isBefore(end);
            Thread.onSpinWait();
        }
    }
}
