package edu.psut.se.gp11.library.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Data entered when adding a copy (FR-03). The size limits match the database columns. */
public class CopyForm {

    @NotBlank(message = "Barcode and shelf location are required")
    @Size(max = 30, message = "Barcode is too long (at most 30 characters)")
    private String barcode;

    @NotBlank(message = "Barcode and shelf location are required")
    @Size(max = 50, message = "Shelf location is too long (at most 50 characters)")
    private String shelfLocation;

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public String getShelfLocation() {
        return shelfLocation;
    }

    public void setShelfLocation(String shelfLocation) {
        this.shelfLocation = shelfLocation;
    }
}
