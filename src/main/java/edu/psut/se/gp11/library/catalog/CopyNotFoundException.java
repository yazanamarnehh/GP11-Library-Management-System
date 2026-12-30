package edu.psut.se.gp11.library.catalog;

public class CopyNotFoundException extends RuntimeException {

    public CopyNotFoundException() {
        super("Copy not found");
    }
}
