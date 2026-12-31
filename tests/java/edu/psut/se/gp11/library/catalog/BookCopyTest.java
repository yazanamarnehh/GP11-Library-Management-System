package edu.psut.se.gp11.library.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;

/** Unit test: status changes follow uml/state-book-copy.puml (FR-03, FR-04, FR-13, FR-17, FR-20). */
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

    @Test
    void checkoutSetsAvailableCopyOnLoan() {
        BookCopy copy = new BookCopy(title(), "BC-1", "A-1");

        copy.checkOut();

        assertThat(copy.getStatus()).isEqualTo(CopyStatus.ON_LOAN);
        assertThatThrownBy(copy::checkOut).isInstanceOf(CatalogRuleException.class)
                .hasMessage("Copy is not available for loan");
    }

    @Test
    void copyOfDeactivatedTitleCannotBeCheckedOut() {
        Title title = title();
        title.deactivate();
        BookCopy copy = new BookCopy(title, "BC-1", "A-1");

        assertThatThrownBy(copy::checkOut).isInstanceOf(CatalogRuleException.class)
                .hasMessage("This title is deactivated");
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void copyOnLoanCanBeReturnedOrLost() {
        BookCopy returned = copyWithStatus(CopyStatus.ON_LOAN);
        returned.returnToShelf();
        assertThat(returned.getStatus()).isEqualTo(CopyStatus.AVAILABLE);

        BookCopy lost = copyWithStatus(CopyStatus.ON_LOAN);
        lost.markLost();
        assertThat(lost.getStatus()).isEqualTo(CopyStatus.LOST);
    }

    @ParameterizedTest
    @EnumSource(value = CopyStatus.class, names = "ON_LOAN", mode = EnumSource.Mode.EXCLUDE)
    void copyThatIsNotOnLoanCannotBeReturnedOrLost(CopyStatus from) {
        BookCopy copy = copyWithStatus(from);

        assertThatThrownBy(copy::returnToShelf).isInstanceOf(CatalogRuleException.class)
                .hasMessage("Copy is not on loan");
        assertThatThrownBy(copy::markLost).isInstanceOf(CatalogRuleException.class);
        assertThat(copy.getStatus()).isEqualTo(from);
    }

    private static Title title() {
        return new Title("9780306406157", "Test title", List.of(new Author("Test author")), "Publisher", 2026,
                new Category("Test"), null, BigDecimal.TEN);
    }

    /** Sets the status directly, so every status can be tested without the steps that lead to it. */
    static BookCopy copyWithStatus(CopyStatus status) {
        BookCopy copy = new BookCopy(null, "BC-1", "A-1");
        ReflectionTestUtils.setField(copy, "status", status);
        return copy;
    }
}
