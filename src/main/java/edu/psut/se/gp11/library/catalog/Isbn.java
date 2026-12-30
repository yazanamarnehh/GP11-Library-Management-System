package edu.psut.se.gp11.library.catalog;

/**
 * Checks ISBNs and converts them to one format (FR-01).
 * An ISBN-10 and its ISBN-13 mean the same book, so both are stored as ISBN-13. Otherwise the same book
 * could be added twice.
 */
public final class Isbn {

    private Isbn() {
    }

    public static boolean isValid(String input) {
        String isbn = clean(input);
        return isValidIsbn10(isbn) || isValidIsbn13(isbn);
    }

    /** Returns the ISBN-13 without hyphens or spaces. */
    public static String toIsbn13(String input) {
        String isbn = clean(input);
        if (isValidIsbn13(isbn)) {
            return isbn;
        }
        if (isValidIsbn10(isbn)) {
            String firstTwelve = "978" + isbn.substring(0, 9);
            return firstTwelve + isbn13CheckDigit(firstTwelve);
        }
        throw new IllegalArgumentException("Invalid ISBN");
    }

    private static String clean(String input) {
        return input == null ? "" : input.replaceAll("[\\s-]", "").toUpperCase();
    }

    /** ISBN-10: digits weighted 10 down to 1 must add up to a multiple of 11 (X means 10). */
    private static boolean isValidIsbn10(String isbn) {
        if (!isbn.matches("[0-9]{9}[0-9X]")) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            char c = isbn.charAt(i);
            int value = c == 'X' ? 10 : c - '0';
            sum += value * (10 - i);
        }
        return sum % 11 == 0;
    }

    private static boolean isValidIsbn13(String isbn) {
        return isbn.matches("97[89][0-9]{10}")
                && isbn.charAt(12) - '0' == isbn13CheckDigit(isbn.substring(0, 12));
    }

    /** ISBN-13: the first 12 digits are weighted 1, 3, 1, 3, ...; the last digit completes a multiple of 10. */
    private static int isbn13CheckDigit(String firstTwelve) {
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = firstTwelve.charAt(i) - '0';
            sum += i % 2 == 0 ? digit : digit * 3;
        }
        return (10 - sum % 10) % 10;
    }
}
