package edu.psut.se.gp11.library.catalog;

/** The title does not exist, or it is inactive and the action needs an active title. */
public class TitleNotFoundException extends RuntimeException {

    public TitleNotFoundException() {
        super("Title not found");
    }
}
