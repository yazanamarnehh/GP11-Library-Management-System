package edu.psut.se.gp11.library.catalog;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface BookCopyRepository extends JpaRepository<BookCopy, Long> {

    boolean existsByBarcode(String barcode);

    // The locked rows cannot be changed or locked by anyone else until the transaction ends (NFR-03).

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<BookCopy> findWithLockByBarcode(String barcode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<BookCopy> findWithLockByIdAndTitleId(Long id, Long titleId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<BookCopy> findWithLockByTitleIdOrderById(Long titleId);
}
