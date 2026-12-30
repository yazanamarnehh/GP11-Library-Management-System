package edu.psut.se.gp11.library.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;

/** Unit test: librarian status changes follow uml/state-book-copy.puml (FR-03, FR-04). */
class BookCopyTest {

    @Test
    void newCopyIsAvailable() {
        assertThat(new BookCopy(null, "BC-1", "A-1").getStatus()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @ParameterizedTest
    @CsvSource({
            "AVAILABLE, DAMAGED", "AVAILABLE, LOST", "AVAILABLE, WITHDRAWN",
            "DAMAGED, AVAILABLE", "LOST, AVAILABLE", "WITHDRAWN, AVAILABLE",
            "DAMAGED, LOST", "LOST, WITHDRAWN", "WITHDRAWN, DAMAGED"})
    void librarianCanChangeStatus(CopyStatus from, CopyStatus to) {
        BookCopy copy = copyWithStatus(from);

        copy.changeStatus(to);

        assertThat(copy.getStatus()).isEqualTo(to);
    }

    @ParameterizedTest
    @EnumSource(names = {"ON_LOAN", "ON_HOLD"})
    void copyOnLoanOrOnHoldCannotBeChanged(CopyStatus from) {
        BookCopy copy = copyWithStatus(from);

        assertThatThrownBy(() -> copy.changeStatus(CopyStatus.AVAILABLE))
                .isInstanceOf(CatalogRuleException.class)
                .hasMessage("Copy is on loan or on hold");
        assertThat(copy.getStatus()).isEqualTo(from);
    }

    @ParameterizedTest
    @EnumSource(names = {"ON_LOAN", "ON_HOLD"})
    void onLoanAndOnHoldCannotBeSetByHand(CopyStatus to) {
        BookCopy copy = copyWithStatus(CopyStatus.AVAILABLE);

        assertThatThrownBy(() -> copy.changeStatus(to)).isInstanceOf(CatalogRuleException.class);
    }

    /** Borrowing does not exist yet (v0.3.0), so the test sets the status directly. */
    static BookCopy copyWithStatus(CopyStatus status) {
        BookCopy copy = new BookCopy(null, "BC-1", "A-1");
        ReflectionTestUtils.setField(copy, "status", status);
        return copy;
    }
}
