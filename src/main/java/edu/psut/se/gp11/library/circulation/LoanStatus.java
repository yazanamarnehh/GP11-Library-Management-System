package edu.psut.se.gp11.library.circulation;

/** Status of a loan, see uml/state-loan.puml. ACTIVE and OVERDUE loans are both "active loans" (BR-02). */
public enum LoanStatus {
    ACTIVE,
    OVERDUE,
    RETURNED,
    LOST
}
