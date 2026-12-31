package edu.psut.se.gp11.library.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.TestcontainersConfiguration;

/**
 * Integration test: pages, service, repositories and PostgreSQL together (FR-01 to FR-06, NFR-02).
 * {@code @Transactional} undoes each test's changes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "LIBRARIAN")
@Import(TestcontainersConfiguration.class)
@Transactional
class CatalogIntegrationTest {

    private static final String ISBN = "9780306406157";
    private static final String OTHER_ISBN = "9780000000019";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CatalogService catalogService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManager entityManager;

    @Test
    void addedTitleIsStoredWithAuthorsInOrder() {
        Long id = catalogService.addTitle(form(ISBN, "Java Basics", "Zaid\nAmal")).getId();

        Title title = reload(id);
        assertThat(title.getAuthors()).extracting(Author::getName).containsExactly("Zaid", "Amal");
        assertThat(title.getCategory().getName()).isEqualTo("Computing");
        assertThat(title.getReplacementPrice()).isEqualByComparingTo("12.500");
        assertThat(title.isActive()).isTrue();
    }

    @Test
    void sameBookCannotBeAddedAgainWithItsIsbn10() {
        catalogService.addTitle(form(ISBN, "Java Basics", "Amal"));

        assertThatThrownBy(() -> catalogService.addTitle(form("0-306-40615-2", "Copycat", "Amal")))
                .isInstanceOf(DuplicateIsbnException.class);
    }

    @Test
    void existingAuthorsAndCategoriesAreReused() {
        Title first = catalogService.addTitle(form(ISBN, "One", "Amal"));
        Title second = catalogService.addTitle(form(OTHER_ISBN, "Two", "AMAL"));

        assertThat(second.getAuthors().getFirst().getId()).isEqualTo(first.getAuthors().getFirst().getId());
        assertThat(second.getCategory().getId()).isEqualTo(first.getCategory().getId());
    }

    @Test
    void editingCanSwapAuthorsAndKeepTheIsbn() {
        Long id = catalogService.addTitle(form(ISBN, "Java Basics", "Zaid\nAmal")).getId();
        entityManager.flush();
        entityManager.clear();

        catalogService.updateTitle(id, form(ISBN, "Java Basics, 2nd edition", "Amal\nZaid"));

        Title title = reload(id);
        assertThat(title.getTitle()).isEqualTo("Java Basics, 2nd edition");
        assertThat(title.getAuthors()).extracting(Author::getName).containsExactly("Amal", "Zaid");
    }

    @Test
    void editingCannotTakeAnotherTitlesIsbn() {
        catalogService.addTitle(form(ISBN, "One", "Amal"));
        Long second = catalogService.addTitle(form(OTHER_ISBN, "Two", "Amal")).getId();

        assertThatThrownBy(() -> catalogService.updateTitle(second, form(ISBN, "Two", "Amal")))
                .isInstanceOf(DuplicateIsbnException.class);
    }

    @Test
    void searchFindsTitlesByTitleAuthorIsbnAndCategory() {
        Long id = catalogService.addTitle(form(ISBN, "Java Basics", "Zaid\nAmal")).getId();
        catalogService.addCopy(id, "BC-1", "A-1");
        BookCopy damaged = catalogService.addCopy(id, "BC-2", "A-1");
        entityManager.flush();
        entityManager.clear();
        catalogService.changeCopyStatus(id, damaged.getId(), CopyStatus.DAMAGED);
        catalogService.addTitle(form(OTHER_ISBN, "Cooking", "Huda"));
        entityManager.flush();

        for (SearchCriteria criteria : List.of(
                new SearchCriteria(SearchType.KEYWORD, "java"),
                new SearchCriteria(SearchType.KEYWORD, "AMAL"),
                new SearchCriteria(SearchType.ISBN, "978-0-306-40615-7"))) {
            List<TitleSearchResult> results = catalogService.searchTitles(criteria);

            assertThat(results).as(criteria.toString()).hasSize(1);
            assertThat(results.getFirst().getTitle()).isEqualTo("Java Basics");
            assertThat(results.getFirst().getAuthors()).isEqualTo("Zaid, Amal");
            assertThat(results.getFirst().getAvailableCopies()).isEqualTo(1);
        }
        assertThat(catalogService.searchTitles(new SearchCriteria(SearchType.CATEGORY, "computing"))).hasSize(2);
        assertThat(catalogService.searchTitles(new SearchCriteria(SearchType.KEYWORD, "%"))).isEmpty();
    }

    @Test
    void deactivatedTitleDisappearsFromSearch() throws Exception {
        Long id = catalogService.addTitle(form(ISBN, "Java Basics", "Amal")).getId();

        mockMvc.perform(post("/librarian/titles/{id}/deactivate", id).with(csrf()))
                .andExpect(flash().attribute("message", "Title deactivated"));
        entityManager.flush();

        assertThat(catalogService.searchTitles(new SearchCriteria(SearchType.KEYWORD, "java"))).isEmpty();
    }

    @Test
    void inactiveTitleCannotBeEdited() throws Exception {
        Long id = catalogService.addTitle(form(ISBN, "Java Basics", "Amal")).getId();
        catalogService.deactivateTitle(id);

        mockMvc.perform(get("/librarian/titles/{id}/edit", id)).andExpect(status().isNotFound());
        assertThatThrownBy(() -> catalogService.updateTitle(id, form(ISBN, "Changed", "Amal")))
                .isInstanceOf(TitleNotFoundException.class);
    }

    @Test
    void copyStatusCannotBeChangedThroughAnotherTitle() throws Exception {
        Long id = catalogService.addTitle(form(ISBN, "One", "Amal")).getId();
        Long otherId = catalogService.addTitle(form(OTHER_ISBN, "Two", "Amal")).getId();
        Long copyId = catalogService.addCopy(id, "BC-1", "A-1").getId();
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(post("/librarian/titles/{id}/copies/{copyId}/status", otherId, copyId).with(csrf())
                        .param("status", "LOST"))
                .andExpect(status().isNotFound());

        assertThat(reload(id).availableCopyCount()).isEqualTo(1);
    }

    @Test
    void titleWithCopyOnLoanCannotBeDeactivated() throws Exception {
        Long id = catalogService.addTitle(form(ISBN, "Java Basics", "Amal")).getId();
        catalogService.addCopy(id, "BC-1", "A-1");
        jdbcTemplate.update("UPDATE book_copy SET status = 'ON_LOAN' WHERE barcode = 'BC-1'");
        entityManager.clear();

        mockMvc.perform(post("/librarian/titles/{id}/deactivate", id).with(csrf()))
                .andExpect(flash().attribute("error", "Title has copies on loan or on hold"));

        assertThat(reload(id).isActive()).isTrue();
    }

    @Test
    void librarianAddsTitleAndCopyThroughThePages() throws Exception {
        String url = mockMvc.perform(post("/librarian/titles").with(csrf()).param("isbn", ISBN).param("title", "Java Basics")
                        .param("authors", "Amal").param("publisher", "Demo Press").param("publicationYear", "2026")
                        .param("category", "Computing").param("replacementPrice", "12.500"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();
        long id = Long.parseLong(url.substring(url.lastIndexOf('/') + 1));

        mockMvc.perform(post("/librarian/titles/{id}/copies", id).with(csrf()).param("barcode", "BC-1").param("shelfLocation", "A-1"))
                .andExpect(redirectedUrl(url));
        entityManager.clear();

        mockMvc.perform(get(url))
                .andExpect(content().string(containsString("BC-1")))
                .andExpect(content().string(containsString("Copies (1 of 1 available)")));
        mockMvc.perform(post("/librarian/titles/{id}/copies", id).with(csrf()).param("barcode", "BC-1").param("shelfLocation", "B-2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Barcode already in use")))
                .andExpect(content().string(containsString("autofocus")));
        mockMvc.perform(post("/librarian/titles/{id}/copies", id).with(csrf()).param("barcode", "").param("shelfLocation", ""))
                .andExpect(content().string(containsString("Barcode and shelf location are required")));
        mockMvc.perform(get("/librarian/titles/{id}/edit", id))
                .andExpect(content().string(containsString("value=\"Java Basics\"")));
    }

    /** NFR-02: at most 2 seconds with 10,000 copies, here 5,000 titles with 2 copies each. */
    @Test
    void searchOverTenThousandCopiesTakesAtMostTwoSeconds() {
        jdbcTemplate.execute("""
                INSERT INTO category (name) VALUES ('Load test');
                INSERT INTO author (name) VALUES ('Load Author');
                INSERT INTO title (isbn, title, publisher, publication_year, replacement_price, category_id)
                SELECT 'L' || n, 'Load title ' || n, 'P', 2026, 10, (SELECT id FROM category WHERE name = 'Load test')
                  FROM generate_series(1, 5000) n;
                INSERT INTO title_author (title_id, author_id, author_order)
                SELECT t.id, a.id, 0 FROM title t, author a WHERE t.isbn LIKE 'L%' AND a.name = 'Load Author';
                INSERT INTO book_copy (barcode, shelf_location, title_id)
                SELECT t.isbn || '-' || n, 'A-1', t.id FROM title t, generate_series(1, 2) n WHERE t.isbn LIKE 'L%';
                """);

        Instant start = Instant.now();
        List<TitleSearchResult> results = catalogService.searchTitles(new SearchCriteria(SearchType.KEYWORD, "load"));
        Duration duration = Duration.between(start, Instant.now());

        assertThat(results).hasSize(5000).allMatch(result -> result.getAvailableCopies() == 2);
        assertThat(duration).isLessThanOrEqualTo(Duration.ofSeconds(2));
    }

    private Title reload(Long id) {
        entityManager.flush();
        entityManager.clear();
        return catalogService.getTitle(id);
    }

    private static TitleForm form(String isbn, String title, String authors) {
        TitleForm form = new TitleForm();
        form.setIsbn(isbn);
        form.setTitle(title);
        form.setAuthors(authors);
        form.setPublisher("Demo Press");
        form.setPublicationYear(2026);
        form.setCategory("Computing");
        form.setReplacementPrice(new BigDecimal("12.500"));
        return form;
    }
}
