package edu.psut.se.gp11.library.catalog;

/** What the user searches by (FR-05). */
public enum SearchType {
    KEYWORD("Title or author"),
    ISBN("ISBN"),
    CATEGORY("Category");

    private final String label;

    SearchType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
