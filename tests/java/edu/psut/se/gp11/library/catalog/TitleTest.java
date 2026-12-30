package edu.psut.se.gp11.library.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Unit test: availability and the deactivation rule (FR-02, FR-05). */
class TitleTest {

    @Test
    void countsOnlyAvailableCopies() {
        Title title = titleWithCopies(CopyStatus.AVAILABLE, CopyStatus.AVAILABLE, CopyStatus.ON_LOAN, CopyStatus.LOST);

        assertThat(title.availableCopyCount()).isEqualTo(2);
    }

    @Test
    void titleWithoutCirculatingCopiesCanBeDeactivated() {
        Title title = titleWithCopies(CopyStatus.AVAILABLE, CopyStatus.DAMAGED);

        title.deactivate();

        assertThat(title.isActive()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(names = {"ON_LOAN", "ON_HOLD"})
    void titleWithCopyOnLoanOrOnHoldCannotBeDeactivated(CopyStatus status) {
        Title title = titleWithCopies(CopyStatus.AVAILABLE, status);

        assertThatThrownBy(title::deactivate)
                .isInstanceOf(CatalogRuleException.class)
                .hasMessage("Title has copies on loan or on hold");
        assertThat(title.isActive()).isTrue();
    }

    private static Title titleWithCopies(CopyStatus... statuses) {
        Title title = new Title("9780306406157", "Test title", List.of(new Author("Test author")), "Publisher",
                2026, new Category("Test"), null, BigDecimal.TEN);
        for (CopyStatus status : statuses) {
            title.getCopies().add(BookCopyTest.copyWithStatus(status));
        }
        return title;
    }
}
