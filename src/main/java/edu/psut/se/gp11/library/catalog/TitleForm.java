package edu.psut.se.gp11.library.catalog;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Data entered on the "Add title" and "Edit title" pages. The size limits match the database columns. */
public class TitleForm {

    private static final int MAX_AUTHOR_NAME_LENGTH = 150;

    @NotBlank(message = "ISBN is required")
    private String isbn;

    @NotBlank(message = "Title is required")
    @Size(max = 255, message = "Title is too long (at most 255 characters)")
    private String title;

    /** One author per line, in the order shown on the book. */
    @NotBlank(message = "At least one author is required")
    private String authors;

    @NotBlank(message = "Publisher is required")
    @Size(max = 150, message = "Publisher is too long (at most 150 characters)")
    private String publisher;

    @NotNull(message = "Publication year is required")
    @Min(value = 1000, message = "Publication year must have 4 digits")
    @Max(value = 9999, message = "Publication year must have 4 digits")
    private Integer publicationYear;

    @NotBlank(message = "Category is required")
    @Size(max = 100, message = "Category is too long (at most 100 characters)")
    private String category;

    private String description;

    @NotNull(message = "Replacement price is required")
    @PositiveOrZero(message = "Replacement price cannot be negative")
    @Digits(integer = 5, fraction = 3, message = "Replacement price must be below 100000 with at most 3 decimals")
    private BigDecimal replacementPrice;

    /** Fills the form with an existing title, for the "Edit title" page. */
    public static TitleForm from(Title title) {
        TitleForm form = new TitleForm();
        form.isbn = title.getIsbn();
        form.title = title.getTitle();
        form.authors = title.getAuthors().stream().map(Author::getName).collect(Collectors.joining("\n"));
        form.publisher = title.getPublisher();
        form.publicationYear = title.getPublicationYear();
        form.category = title.getCategory().getName();
        form.description = title.getDescription();
        form.replacementPrice = title.getReplacementPrice();
        return form;
    }

    /** The author names without empty lines and without repeated names. */
    public List<String> authorNames() {
        List<String> names = new ArrayList<>();
        if (authors != null) {
            for (String line : authors.split("\\R")) {
                String name = line.strip();
                if (!name.isEmpty() && names.stream().noneMatch(name::equalsIgnoreCase)) {
                    names.add(name);
                }
            }
        }
        return names;
    }

    @AssertTrue(message = "An author name is too long (at most 150 characters)")
    public boolean isAuthorNamesShortEnough() {
        return authorNames().stream().allMatch(name -> name.length() <= MAX_AUTHOR_NAME_LENGTH);
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthors() {
        return authors;
    }

    public void setAuthors(String authors) {
        this.authors = authors;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public Integer getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(Integer publicationYear) {
        this.publicationYear = publicationYear;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getReplacementPrice() {
        return replacementPrice;
    }

    public void setReplacementPrice(BigDecimal replacementPrice) {
        this.replacementPrice = replacementPrice;
    }
}
