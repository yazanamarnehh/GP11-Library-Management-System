package edu.psut.se.gp11.library.fine;

public class FineNotFoundException extends RuntimeException {

    public FineNotFoundException() {
        super("Fine not found");
    }
}
