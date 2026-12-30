package edu.psut.se.gp11.library.catalog;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import edu.psut.se.gp11.library.security.SecurityConfig;

/** Component test: catalog controller and pages, with a mocked service (FR-01, FR-05, FR-06). */
@WebMvcTest(CatalogController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "LIBRARIAN")
class CatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CatalogService catalogService;

    @Test
    void homeOpensSearch() throws Exception {
        mockMvc.perform(get("/")).andExpect(redirectedUrl("/catalog/search"));
    }

    @Test
    void searchPageOpensWithoutSearching() throws Exception {
        mockMvc.perform(get("/catalog/search")).andExpect(status().isOk());

        verify(catalogService, never()).searchTitles(any());
    }

    @Test
    void emptySearchTermIsRefused() throws Exception {
        mockMvc.perform(get("/catalog/search").param("q", " "))
                .andExpect(content().string(containsString("Please enter a search term")));

        verify(catalogService, never()).searchTitles(any());
    }

    @Test
    void invalidIsbnSearchIsRefused() throws Exception {
        mockMvc.perform(get("/catalog/search").param("type", "ISBN").param("q", "123"))
                .andExpect(content().string(containsString("Invalid ISBN")));

        verify(catalogService, never()).searchTitles(any());
    }

    @Test
    void searchWithoutMatchesSaysSo() throws Exception {
        when(catalogService.searchTitles(any())).thenReturn(List.of());

        mockMvc.perform(get("/catalog/search").param("q", "java"))
                .andExpect(content().string(containsString("No titles found")));
    }

    @Test
    void unknownTitleGivesNotFoundPage() throws Exception {
        when(catalogService.getTitle(99L)).thenThrow(new TitleNotFoundException());

        mockMvc.perform(get("/catalog/titles/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Title not found")));
    }

    @Test
    void incompleteTitleFormShowsAllErrorsAndSavesNothing() throws Exception {
        mockMvc.perform(post("/librarian/titles").with(csrf()).param("isbn", "123").param("publicationYear", "abc")
                        .param("replacementPrice", "-1"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("titleForm", "isbn", "title", "authors", "publisher",
                        "publicationYear", "category", "replacementPrice"))
                .andExpect(content().string(containsString("Invalid ISBN")))
                .andExpect(content().string(containsString("Publication year must be a number")))
                .andExpect(content().string(containsString("Replacement price cannot be negative")));

        verify(catalogService, never()).addTitle(any());
    }

    @Test
    void duplicateIsbnLinksToTheExistingTitle() throws Exception {
        when(catalogService.addTitle(any())).thenThrow(new DuplicateIsbnException(7L));

        mockMvc.perform(post("/librarian/titles").with(csrf()).param("isbn", "9780306406157").param("title", "T")
                        .param("authors", "A").param("publisher", "P").param("publicationYear", "2026")
                        .param("category", "C").param("replacementPrice", "10"))
                .andExpect(content().string(containsString("A title with this ISBN already exists")))
                .andExpect(content().string(containsString("/catalog/titles/7")));
    }
}
