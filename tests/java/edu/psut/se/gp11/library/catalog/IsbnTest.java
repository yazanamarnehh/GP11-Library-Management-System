package edu.psut.se.gp11.library.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit test: ISBN check digits and conversion (FR-01). */
class IsbnTest {

    @ParameterizedTest
    @ValueSource(strings = {"9780306406157", "978-0-306-40615-7", "0306406152", "0-306-40615-2", "080442957X", "080442957x"})
    void acceptsValidIsbns(String isbn) {
        assertThat(Isbn.isValid(isbn)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"9780306406158", "0306406153", "978030640615", "9770306406157", "X306406152", "abc"})
    void rejectsInvalidIsbns(String isbn) {
        assertThat(Isbn.isValid(isbn)).isFalse();
    }

    @Test
    void isbn10AndIsbn13OfTheSameBookBecomeTheSameValue() {
        assertThat(Isbn.toIsbn13("0-306-40615-2")).isEqualTo("9780306406157");
        assertThat(Isbn.toIsbn13("978-0-306-40615-7")).isEqualTo("9780306406157");
    }

    @Test
    void convertingAnInvalidIsbnFails() {
        assertThatThrownBy(() -> Isbn.toIsbn13("123")).isInstanceOf(IllegalArgumentException.class);
    }
}
