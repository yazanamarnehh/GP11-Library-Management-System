package edu.psut.se.gp11.library.circulation;

public class LoanNotFoundException extends RuntimeException {

    public LoanNotFoundException() {
        super("Loan not found");
    }
}
