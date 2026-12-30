package edu.psut.se.gp11.library.catalog;

/** A catalog rule refuses the action. The message is shown to the user. */
public class CatalogRuleException extends RuntimeException {

    public CatalogRuleException(String message) {
        super(message);
    }
}
