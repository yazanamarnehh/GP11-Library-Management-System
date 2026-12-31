package edu.psut.se.gp11.library.reservation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /** BR-09 */
    @Query("SELECT count(r) FROM Reservation r WHERE r.member.id = :memberId AND r.status IN (WAITING, READY)")
    int countActive(@Param("memberId") Long memberId);

    @Query("""
            SELECT count(r) > 0 FROM Reservation r
             WHERE r.member.id = :memberId AND r.title.id = :titleId AND r.status IN (WAITING, READY)
            """)
    boolean hasActive(@Param("memberId") Long memberId, @Param("titleId") Long titleId);

    /** BR-09. The query is here because circulation already uses this package, and packages must not form a circle. */
    @Query("""
            SELECT count(l) > 0 FROM Loan l
             WHERE l.member.id = :memberId AND l.copy.title.id = :titleId AND l.status IN (ACTIVE, OVERDUE)
            """)
    boolean hasTitleOnLoan(@Param("memberId") Long memberId, @Param("titleId") Long titleId);

    /** The first in the queue (FR-23). */
    Optional<Reservation> findFirstByTitleIdAndStatusOrderByCreatedAtAscIdAsc(Long titleId, ReservationStatus status);

    /** BR-03: somebody else is waiting for the title. */
    boolean existsByTitleIdAndStatusAndMemberIdNot(Long titleId, ReservationStatus status, Long memberId);

    /** At most one, because of the index uq_reservation_held_copy (FR-26). */
    @Query("SELECT r FROM Reservation r JOIN FETCH r.member WHERE r.heldCopy.id = :copyId AND r.status = READY")
    Optional<Reservation> findReadyByCopy(@Param("copyId") Long copyId);

    @Query("""
            SELECT r FROM Reservation r JOIN FETCH r.title LEFT JOIN FETCH r.heldCopy
             WHERE r.member.userAccount.id = :accountId AND r.status IN (WAITING, READY)
             ORDER BY r.createdAt, r.id
            """)
    List<Reservation> findActiveOfAccount(@Param("accountId") Long accountId);

    /** FR-25: how many members are in front of this reservation. */
    @Query("""
            SELECT count(r) FROM Reservation r
             WHERE r.title.id = :titleId AND r.status = WAITING
               AND (r.createdAt < :createdAt OR (r.createdAt = :createdAt AND r.id < :id))
            """)
    int countWaitingBefore(@Param("titleId") Long titleId, @Param("createdAt") LocalDateTime createdAt,
            @Param("id") Long id);

    /** FR-24 */
    @Query("SELECT r.id FROM Reservation r WHERE r.status = READY AND r.holdExpiresAt <= :now ORDER BY r.id")
    List<Long> findExpiredHolds(@Param("now") LocalDateTime now);

    // Only values, no entities, so that the reservation is read fresh after the title and the copy are locked.

    @Query("SELECT r.title.id FROM Reservation r WHERE r.id = :id")
    Optional<Long> findTitleId(@Param("id") Long id);

    @Query("SELECT r.heldCopy.barcode FROM Reservation r WHERE r.id = :id")
    Optional<String> findHeldBarcode(@Param("id") Long id);
}
