package edu.psut.se.gp11.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration test: Flyway creates the catalog tables on an empty PostgreSQL (NFR-04),
 * and the database refuses duplicate ISBNs (FR-01) and barcodes (FR-03).
 * {@code @Transactional} undoes each test's inserts.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class CatalogMigrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migrationCreatesCatalogTables() {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'", String.class);

        assertThat(tables).contains("category", "author", "title", "title_author", "book_copy");
    }

    @Test
    void duplicateIsbnIsRejected() {
        long categoryId = insertCategory();
        insertTitle("9780000000001", categoryId);

        assertThatThrownBy(() -> insertTitle("9780000000001", categoryId))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("uq_title_isbn");
    }

    @Test
    void duplicateBarcodeIsRejected() {
        long titleId = insertTitle("9780000000001", insertCategory());
        insertCopy("BC-0001", titleId);

        assertThatThrownBy(() -> insertCopy("BC-0001", titleId))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("uq_book_copy_barcode");
    }

    private long insertCategory() {
        return jdbcTemplate.queryForObject(
                "INSERT INTO category (name) VALUES ('Test category') RETURNING id", Long.class);
    }

    private long insertTitle(String isbn, long categoryId) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO title (isbn, title, publisher, publication_year, replacement_price, category_id)
                VALUES (?, 'Test title', 'Test publisher', 2026, 10.000, ?) RETURNING id
                """, Long.class, isbn, categoryId);
    }

    private void insertCopy(String barcode, long titleId) {
        jdbcTemplate.update("INSERT INTO book_copy (barcode, shelf_location, title_id) VALUES (?, 'A-1', ?)",
                barcode, titleId);
    }
}
