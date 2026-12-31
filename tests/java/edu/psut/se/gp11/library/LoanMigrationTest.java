package edu.psut.se.gp11.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Integration test: the V4 migration inserts the policy and protects active loans (NFR-03, NFR-04, BR-01 to BR-10). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class LoanMigrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void policyHasTheValuesOfTheRequirements() {
        Map<String, Object> policy = jdbcTemplate.queryForMap("SELECT * FROM lending_policy");

        assertThat(policy)
                .containsEntry("loan_period_days", 14).containsEntry("max_active_loans", 5)
                .containsEntry("max_renewals", 2).containsEntry("renewal_period_days", 14)
                .containsEntry("fine_per_day", new BigDecimal("0.250"))
                .containsEntry("fine_block_threshold", new BigDecimal("5.000"))
                .containsEntry("hold_period_days", 3).containsEntry("max_active_reservations", 3)
                .containsEntry("due_soon_days", 2);
    }

    @Test
    void secondPolicyRowIsRefused() {
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO lending_policy SELECT 2, loan_period_days, max_active_loans, max_renewals,
                       renewal_period_days, fine_per_day, fine_block_threshold, hold_period_days,
                       max_active_reservations, due_soon_days, NULL, NULL FROM lending_policy
                """)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ACTIVE", "OVERDUE"})
    void copyCannotHaveTwoActiveLoans(String firstStatus) {
        long[] ids = insertCopyMemberAndAccount();
        insertLoan(ids, firstStatus);

        assertThatThrownBy(() -> insertLoan(ids, "ACTIVE"))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("uq_loan_active_copy");
    }

    @ParameterizedTest
    @ValueSource(strings = {"RETURNED", "LOST"})
    void finishedLoanDoesNotBlockTheCopy(String firstStatus) {
        long[] ids = insertCopyMemberAndAccount();
        insertLoan(ids, firstStatus);

        assertThatCode(() -> insertLoan(ids, "ACTIVE")).doesNotThrowAnyException();
    }

    private long[] insertCopyMemberAndAccount() {
        long category = insert("INSERT INTO category (name) VALUES ('Loan migration') RETURNING id");
        long title = insert("""
                INSERT INTO title (isbn, title, publisher, publication_year, replacement_price, category_id)
                VALUES ('9780000000002', 'T', 'P', 2026, 10, ?) RETURNING id""", category);
        long copy = insert("INSERT INTO book_copy (barcode, shelf_location, title_id) VALUES ('LM-1', 'A', ?) RETURNING id",
                title);
        long account = insert("""
                INSERT INTO user_account (email, password_hash, role, created_at)
                VALUES ('lm@library.test', 'x', 'MEMBER', now()) RETURNING id""");
        long member = insert("""
                INSERT INTO member (member_number, full_name, membership_expiry, user_account_id)
                VALUES ('LM-1', 'Test', current_date, ?) RETURNING id""", account);
        return new long[] {copy, member, account};
    }

    private void insertLoan(long[] ids, String status) {
        jdbcTemplate.update("""
                INSERT INTO loan (copy_id, member_id, checkout_date, due_date, status, checked_out_by, checked_out_at)
                VALUES (?, ?, current_date, current_date + 14, ?, ?, now())
                """, ids[0], ids[1], status, ids[2]);
    }

    private long insert(String sql, Object... values) {
        return jdbcTemplate.queryForObject(sql, Long.class, values);
    }
}
