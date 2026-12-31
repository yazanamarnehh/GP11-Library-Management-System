package edu.psut.se.gp11.library.fine;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FineRepository extends JpaRepository<Fine, Long> {

    /** The row stays locked until the transaction ends, so two payments cannot pay more than is owed (NFR-03). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Fine f WHERE f.id = :fineId")
    Optional<Fine> lockById(@Param("fineId") Long fineId);

    Optional<Fine> findByLoanId(Long loanId);

    /**
     * What the member still owes (BR-05), added up in the database. It loads no entities on purpose: checkout asks
     * this before it locks the copy, and a copy loaded earlier would keep its old state after the lock.
     */
    @Query(nativeQuery = true, value = """
            SELECT coalesce(sum(f.amount - coalesce(p.paid, 0)), 0)
              FROM fine f
              LEFT JOIN (SELECT fine_id, sum(amount) AS paid FROM payment GROUP BY fine_id) p ON p.fine_id = f.id
             WHERE f.member_id = :memberId AND f.status = 'UNPAID'
            """)
    BigDecimal sumOutstanding(@Param("memberId") Long memberId);

    /** Loads each fine with everything the fine pages show, in one query, the newest first (FR-29, FR-30). */
    @Query("""
            SELECT f FROM Fine f JOIN FETCH f.member JOIN FETCH f.loan l JOIN FETCH l.copy c JOIN FETCH c.title
              LEFT JOIN FETCH f.payments p LEFT JOIN FETCH p.recordedBy LEFT JOIN FETCH f.waivedBy
             WHERE f.member.id = :memberId
             ORDER BY f.createdAt DESC, f.id DESC
            """)
    List<Fine> findFines(@Param("memberId") Long memberId);
}
