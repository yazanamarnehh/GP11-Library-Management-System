package edu.psut.se.gp11.library.catalog;

import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Catalog use cases UC-01 to UC-04 (FR-01 to FR-06). Each method runs in one transaction. */
@Service
@Transactional(readOnly = true)
public class CatalogService {

    private final TitleRepository titleRepository;
    private final BookCopyRepository bookCopyRepository;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;

    public CatalogService(TitleRepository titleRepository, BookCopyRepository bookCopyRepository,
            AuthorRepository authorRepository, CategoryRepository categoryRepository) {
        this.titleRepository = titleRepository;
        this.bookCopyRepository = bookCopyRepository;
        this.authorRepository = authorRepository;
        this.categoryRepository = categoryRepository;
    }

    /** FR-05: active titles that match, each with its number of available copies. */
    public List<TitleSearchResult> searchTitles(SearchCriteria criteria) {
        String term = criteria.type() == SearchType.ISBN
                ? Isbn.toIsbn13(criteria.term())
                : criteria.term().strip();
        return titleRepository.searchActiveWithAvailability(criteria.type().name(), term);
    }

    /** FR-06: the title with its authors, category and copies. */
    public Title getTitle(Long titleId) {
        return titleRepository.findWithDetailsById(titleId).orElseThrow(TitleNotFoundException::new);
    }

    /** For changes: an inactive title cannot be edited and its copies cannot be changed. */
    public Title getActiveTitle(Long titleId) {
        Title title = getTitle(titleId);
        if (!title.isActive()) {
            throw new TitleNotFoundException();
        }
        return title;
    }

    public List<String> getCategoryNames() {
        return categoryRepository.findAllByOrderByName().stream().map(Category::getName).toList();
    }

    /** FR-01 */
    @Transactional
    public Title addTitle(TitleForm form) {
        String isbn = Isbn.toIsbn13(form.getIsbn());
        requireUnusedIsbn(isbn, null);

        Title title = new Title(isbn, form.getTitle().strip(), findOrCreateAuthors(form.authorNames()),
                form.getPublisher().strip(), form.getPublicationYear(), findOrCreateCategory(form.getCategory()),
                form.getDescription(), form.getReplacementPrice());
        return saveTitle(title);
    }

    /** FR-02: edit */
    @Transactional
    public void updateTitle(Long titleId, TitleForm form) {
        Title title = getActiveTitle(titleId);
        String isbn = Isbn.toIsbn13(form.getIsbn());
        requireUnusedIsbn(isbn, titleId);

        title.update(isbn, form.getTitle().strip(), findOrCreateAuthors(form.authorNames()),
                form.getPublisher().strip(), form.getPublicationYear(), findOrCreateCategory(form.getCategory()),
                form.getDescription(), form.getReplacementPrice());
        saveTitle(title);
    }

    /**
     * FR-02: a deactivated title stays in the database but no longer appears in search. The copies are locked
     * first, so none of them can be lent between the check and the change.
     */
    @Transactional
    public void deactivateTitle(Long titleId) {
        bookCopyRepository.findWithLockByTitleIdOrderById(titleId);
        getTitle(titleId).deactivate();
    }

    /** FR-03, see uml/seq-catalog-add-copy.puml */
    @Transactional
    public BookCopy addCopy(Long titleId, String barcode, String shelfLocation) {
        Title title = titleRepository.findById(titleId)
                .filter(Title::isActive)
                .orElseThrow(TitleNotFoundException::new);
        String cleanBarcode = barcode.strip();
        if (bookCopyRepository.existsByBarcode(cleanBarcode)) {
            throw new DuplicateBarcodeException();
        }
        try {
            return bookCopyRepository.saveAndFlush(new BookCopy(title, cleanBarcode, shelfLocation.strip()));
        } catch (DataIntegrityViolationException e) {
            // Another librarian added the same barcode after our check: the UNIQUE constraint stopped us.
            throw new DuplicateBarcodeException();
        }
    }

    /** FR-04, see uml/state-book-copy.puml. Without the lock, this could overwrite ON_LOAN during a checkout. */
    @Transactional
    public BookCopy changeCopyStatus(Long titleId, Long copyId, CopyStatus newStatus) {
        Optional<BookCopy> lockedCopy = bookCopyRepository.findWithLockByIdAndTitleId(copyId, titleId);
        getActiveTitle(titleId);
        BookCopy copy = lockedCopy.orElseThrow(CopyNotFoundException::new);
        copy.changeStatus(newStatus);
        return copy;
    }

    /**
     * For checkout, return and mark lost (FR-13, FR-17, FR-20): finds the copy and locks it until the caller's transaction ends (NFR-03).
     * MANDATORY: a lock is useless without a surrounding transaction, so calling it without one is an error.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public BookCopy lockCopy(String barcode) {
        return bookCopyRepository.findWithLockByBarcode(barcode.strip()).orElseThrow(CopyNotFoundException::new);
    }

    /** For reservations (FR-22 to FR-25): locks the title. Lock it before a copy, never after. MANDATORY: see lockCopy(). */
    @Transactional(propagation = Propagation.MANDATORY)
    public Title lockTitle(Long titleId) {
        return titleRepository.lockById(titleId).orElseThrow(TitleNotFoundException::new);
    }

    /** For a return (FR-23): the copy may go to a waiting member, so its title is locked before the copy. */
    @Transactional(propagation = Propagation.MANDATORY)
    public BookCopy lockTitleAndCopy(String barcode) {
        lockTitle(bookCopyRepository.findTitleIdByBarcode(barcode.strip()).orElseThrow(CopyNotFoundException::new));
        return lockCopy(barcode);
    }

    public boolean hasAvailableCopy(Long titleId) {
        return bookCopyRepository.existsByTitleIdAndStatus(titleId, CopyStatus.AVAILABLE);
    }

    /** @param ownTitleId the title being edited, which may keep its ISBN; null for a new title */
    private void requireUnusedIsbn(String isbn, Long ownTitleId) {
        titleRepository.findByIsbn(isbn)
                .filter(existing -> !existing.getId().equals(ownTitleId))
                .ifPresent(existing -> {
                    throw new DuplicateIsbnException(existing.getId());
                });
    }

    private Title saveTitle(Title title) {
        try {
            return titleRepository.saveAndFlush(title);
        } catch (DataIntegrityViolationException e) {
            // Another librarian used the same ISBN after our check: the UNIQUE constraint stopped us.
            throw new DuplicateIsbnException(null);
        }
    }

    private List<Author> findOrCreateAuthors(List<String> names) {
        return names.stream()
                .map(name -> authorRepository.findFirstByNameIgnoreCaseOrderById(name)
                        .orElseGet(() -> authorRepository.save(new Author(name))))
                .toList();
    }

    private Category findOrCreateCategory(String name) {
        String cleanName = name.strip();
        return categoryRepository.findFirstByNameIgnoreCaseOrderById(cleanName)
                .orElseGet(() -> categoryRepository.save(new Category(cleanName)));
    }
}
