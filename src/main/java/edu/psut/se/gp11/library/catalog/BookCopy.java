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
