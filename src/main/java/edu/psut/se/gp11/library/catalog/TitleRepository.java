package edu.psut.se.gp11.library.catalog;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TitleRepository extends JpaRepository<Title, Long> {

    Optional<Title> findByIsbn(String isbn);

    /** The row stays locked until the transaction ends, so the queue of a title changes one step at a time (NFR-03). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Title t WHERE t.id = :id")
    Optional<Title> lockById(@Param("id") Long id);

    /** Loads the title with everything the details page shows, in one query. */
    @EntityGraph(attributePaths = {"category", "authors", "copies"})
    Optional<Title> findWithDetailsById(Long id);

    /**
     * Finds active titles and counts their available copies in one query (FR-05, NFR-02).
     * Only the condition that belongs to the chosen search type can be true.
     */
    @Query(nativeQuery = true, value = """
            SELECT t.id               AS "id",
                   t.title            AS "title",
                   t.publication_year AS "publicationYear",
                   c.name             AS "category",
                   (SELECT string_agg(a.name, ', ' ORDER BY ta.author_order)
                      FROM title_author ta JOIN author a ON a.id = ta.author_id
                     WHERE ta.title_id = t.id) AS "authors",
                   (SELECT count(*)
                      FROM book_copy bc
                     WHERE bc.title_id = t.id AND bc.status = 'AVAILABLE') AS "availableCopies"
              FROM title t JOIN category c ON c.id = t.category_id
             WHERE t.active
               AND (   (:type = 'KEYWORD'
                        AND (position(lower(:term) IN lower(t.title)) > 0
                             OR EXISTS (SELECT 1
                                          FROM title_author ta JOIN author a ON a.id = ta.author_id
                                         WHERE ta.title_id = t.id
                                           AND position(lower(:term) IN lower(a.name)) > 0)))
                    OR (:type = 'ISBN' AND t.isbn = :term)
                    OR (:type = 'CATEGORY' AND lower(c.name) = lower(:term)))
             ORDER BY t.title, t.id
            """)
    List<TitleSearchResult> searchActiveWithAvailability(@Param("type") String type, @Param("term") String term);
}
