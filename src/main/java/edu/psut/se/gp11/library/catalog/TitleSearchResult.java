package edu.psut.se.gp11.library.catalog;

/** One row of the search results. Spring Data fills it from the columns of the search query. */
public interface TitleSearchResult {

    Long getId();

    String getTitle();

    String getAuthors();

    int getPublicationYear();

    String getCategory();

    long getAvailableCopies();
}
