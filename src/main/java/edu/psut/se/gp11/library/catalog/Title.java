package edu.psut.se.gp11.library.catalog;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;

/** Catalog entry for a book (FR-01). Its physical items are {@link BookCopy} objects. */
@Entity
public class Title {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Always stored as ISBN-13 without hyphens, see {@link Isbn}. */
    private String isbn;

    private String title;

    private String publisher;

    private int publicationYear;

    private String description;

    private BigDecimal replacementPrice;

    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToMany
    @JoinTable(name = "title_author",
            joinColumns = @JoinColumn(name = "title_id"),
            inverseJoinColumns = @JoinColumn(name = "author_id"))
    @OrderColumn(name = "author_order")
    private List<Author> authors = new ArrayList<>();

    @OneToMany(mappedBy = "title")
    @OrderBy("barcode")
    private Set<BookCopy> copies = new LinkedHashSet<>();

    protected Title() {
        // required by JPA
    }

    public Title(String isbn, String title, List<Author> authors, String publisher, int publicationYear,
            Category category, String description, BigDecimal replacementPrice) {
        update(isbn, title, authors, publisher, publicationYear, category, description, replacementPrice);
    }

    /** Replaces the editable details (FR-02). */
    public final void update(String isbn, String title, List<Author> authors, String publisher,
            int publicationYear, Category category, String description, BigDecimal replacementPrice) {
        this.isbn = isbn;
        this.title = title;
        // A new list makes Hibernate delete and re-insert the title_author rows. Changing the old list
        // row by row could break the (title_id, author_id) primary key when authors swap places.
        this.authors = new ArrayList<>(authors);
        this.publisher = publisher;
        this.publicationYear = publicationYear;
        this.category = category;
        this.description = description;
        this.replacementPrice = replacementPrice;
    }

    /** Number of copies that can be borrowed now. */
    public int availableCopyCount() {
        return (int) copies.stream().filter(BookCopy::isAvailable).count();
    }

    /** False while any copy is on loan or on hold (FR-02). */
    public boolean canDeactivate() {
        return copies.stream().noneMatch(copy -> copy.getStatus().isInCirculation());
    }

    public void deactivate() {
        if (!canDeactivate()) {
            throw new CatalogRuleException("Title has copies on loan or on hold");
        }
        active = false;
    }

    public Long getId() {
        return id;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public String getPublisher() {
        return publisher;
    }

    public int getPublicationYear() {
        return publicationYear;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getReplacementPrice() {
        return replacementPrice;
    }

    public boolean isActive() {
        return active;
    }

    public Category getCategory() {
        return category;
    }

    public List<Author> getAuthors() {
        return authors;
    }

    public Set<BookCopy> getCopies() {
        return copies;
    }
}
