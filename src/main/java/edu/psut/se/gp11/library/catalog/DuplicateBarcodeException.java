package edu.psut.se.gp11.library.catalog;

/** Another copy already has this barcode (FR-03). */
public class DuplicateBarcodeException extends RuntimeException {

    public DuplicateBarcodeException() {
        super("Barcode already in use");
    }
}
