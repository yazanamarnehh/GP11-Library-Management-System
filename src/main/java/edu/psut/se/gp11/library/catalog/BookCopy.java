package edu.psut.se.gp11.library.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Physical copy of a title, identified by its barcode (FR-03). */
@Entity
public class BookCopy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String barcode;

    private String shelfLocation;

    @Enumerated(EnumType.STRING)
    private CopyStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "title_id")
    private Title title;

    protected BookCopy() {
        // required by JPA
    }

    /** A new copy is always AVAILABLE (FR-03). */
    public BookCopy(Title title, String barcode, String shelfLocation) {
        this.title = title;
        this.barcode = barcode;
        this.shelfLocation = shelfLocation;
        this.status = CopyStatus.AVAILABLE;
    }

    public boolean isAvailable() {
        return status == CopyStatus.AVAILABLE;
    }

    /**
     * Status change made by the librarian (FR-04): any change between AVAILABLE, DAMAGED, LOST and
     * WITHDRAWN. Moving into or out of ON_LOAN and ON_HOLD belongs to checkout, return and reservations.
     */
    public void changeStatus(CopyStatus newStatus) {
        if (status.isInCirculation()) {
            throw new CatalogRuleException("Copy is on loan or on hold");
        }
        if (newStatus.isInCirculation()) {
            throw new CatalogRuleException("A copy cannot be set to " + newStatus + " by hand");
        }
        status = newStatus;
    }

    /** Checkout (FR-13, FR-14). Refused unless the title is active and the copy is AVAILABLE. */
    public void checkOut() {
        if (!title.isActive()) {
            throw new CatalogRuleException("This title is deactivated");
        }
        if (!isAvailable()) {
            throw new CatalogRuleException("Copy is not available for loan");
        }
        status = CopyStatus.ON_LOAN;
    }

    public boolean isOnHold() {
        return status == CopyStatus.ON_HOLD;
    }

    /** The copy is kept for the member whose reservation is READY (FR-23). */
    public void hold() {
        if (!isAvailable()) {
            throw new CatalogRuleException("Copy is not available");
        }
        status = CopyStatus.ON_HOLD;
    }

    /** The hold ends: collected, cancelled or expired (FR-24 to FR-26). */
    public void releaseHold() {
        if (!isOnHold()) {
            throw new CatalogRuleException("Copy is not on hold");
        }
        status = CopyStatus.AVAILABLE;
    }

    /** Return (FR-17): the copy can be lent again. */
    public void returnToShelf() {
        requireOnLoan();
        status = CopyStatus.AVAILABLE;
    }

    /** The borrowed copy is lost (FR-20). A copy that is not on loan is set to LOST with changeStatus instead. */
    public void markLost() {
        requireOnLoan();
        status = CopyStatus.LOST;
    }

    private void requireOnLoan() {
        if (status != CopyStatus.ON_LOAN) {
            throw new CatalogRuleException("Copy is not on loan");
        }
    }

    public Long getId() {
        return id;
    }

    public String getBarcode() {
        return barcode;
    }

    public String getShelfLocation() {
        return shelfLocation;
    }

    public CopyStatus getStatus() {
        return status;
    }

    public Title getTitle() {
        return title;
    }
}
