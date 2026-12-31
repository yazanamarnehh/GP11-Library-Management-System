package edu.psut.se.gp11.library.circulation;

import jakarta.validation.constraints.NotBlank;

/** Data entered at the checkout desk (FR-13). */
public class CheckoutForm {

    @NotBlank(message = "Member number is required")
    private String memberNumber;

    @NotBlank(message = "Barcode is required")
    private String barcode;

    public String getMemberNumber() {
        return memberNumber;
    }

    public void setMemberNumber(String memberNumber) {
        this.memberNumber = memberNumber;
    }

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }
}
