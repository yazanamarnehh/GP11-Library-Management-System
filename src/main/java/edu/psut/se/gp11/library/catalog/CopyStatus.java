package edu.psut.se.gp11.library.catalog;

/** Status of a physical copy. The allowed changes are drawn in uml/state-book-copy.puml. */
public enum CopyStatus {
    AVAILABLE,
    ON_LOAN,
    ON_HOLD,
    LOST,
    DAMAGED,
    WITHDRAWN;

    /** True when a loan or a reservation controls the copy, so the librarian may not change it (FR-04). */
    public boolean isInCirculation() {
        return this == ON_LOAN || this == ON_HOLD;
    }
}
