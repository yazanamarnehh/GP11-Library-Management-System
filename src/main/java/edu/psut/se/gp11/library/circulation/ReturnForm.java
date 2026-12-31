package edu.psut.se.gp11.library.circulation;

import jakarta.validation.constraints.NotBlank;

/** Data entered at the return desk (FR-17). */
public class ReturnForm {

    @NotBlank(message = "Barcode is required")
    private String barcode;

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }
}
