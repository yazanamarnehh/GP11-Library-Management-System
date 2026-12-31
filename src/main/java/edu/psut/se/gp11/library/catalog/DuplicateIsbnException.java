package edu.psut.se.gp11.library.catalog;

/** Another title already has this ISBN (FR-01). */
public class DuplicateIsbnException extends RuntimeException {

    private final Long existingTitleId;

    /** @param existingTitleId the title to link to, or null when it is not known */
    public DuplicateIsbnException(Long existingTitleId) {
        super("A title with this ISBN already exists");
        this.existingTitleId = existingTitleId;
    }

    public Long getExistingTitleId() {
        return existingTitleId;
    }
}
