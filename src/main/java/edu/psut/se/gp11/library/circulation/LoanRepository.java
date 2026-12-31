package edu.psut.se.gp11.library.circulation;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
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
}
