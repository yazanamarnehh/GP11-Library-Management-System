package edu.psut.se.gp11.library.circulation;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    /** BR-02: overdue loans count too. */
    @Query("SELECT count(l) FROM Loan l WHERE l.member.id = :memberId AND l.status IN (ACTIVE, OVERDUE)")
    int countActiveLoans(@Param("memberId") Long memberId);

    /** Loads each loan with everything the loan pages show, in one query (FR-15, FR-16). */
    @Query("""
            SELECT l FROM Loan l JOIN FETCH l.copy c JOIN FETCH c.title JOIN FETCH l.checkedOutBy
             WHERE l.member.id = :memberId AND l.status IN (ACTIVE, OVERDUE)
             ORDER BY l.dueDate, l.id
            """)
    List<Loan> findActiveLoans(@Param("memberId") Long memberId);

    /** At most one, because of the index uq_loan_active_copy (FR-17, FR-20). */
    @Query("""
            SELECT l FROM Loan l JOIN FETCH l.copy c JOIN FETCH c.title JOIN FETCH l.member
             WHERE c.id = :copyId AND l.status IN (ACTIVE, OVERDUE)
            """)
    Optional<Loan> findActiveLoanOfCopy(@Param("copyId") Long copyId);

    @Query("SELECT l.copy.barcode FROM Loan l WHERE l.id = :loanId")
    Optional<String> findBarcodeOfLoan(@Param("loanId") Long loanId);

    /** FR-18: one UPDATE for all late loans. @return how many loans were changed */
    @Modifying
    @Query("UPDATE Loan l SET l.status = OVERDUE WHERE l.status = ACTIVE AND l.dueDate < :today")
    int markOverdue(@Param("today") LocalDate today);

    /** FR-19: the longest overdue first. */
    @Query("""
            SELECT l FROM Loan l JOIN FETCH l.copy c JOIN FETCH c.title JOIN FETCH l.member
             WHERE l.status = OVERDUE
             ORDER BY l.dueDate, l.id
            """)
    List<Loan> findOverdueLoans();
}
