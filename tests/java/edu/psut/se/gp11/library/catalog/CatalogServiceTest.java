package edu.psut.se.gp11.library.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

/** Unit test: catalog service rules with mocked repositories (FR-03, FR-04, FR-05). */
@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock
    private TitleRepository titleRepository;
    @Mock
    private BookCopyRepository bookCopyRepository;
    @Mock
    private AuthorRepository authorRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @InjectMocks
    private CatalogService catalogService;

    @Test
    void addCopySavesAnAvailableCopyWithoutSurroundingSpaces() {
        when(titleRepository.findById(1L)).thenReturn(Optional.of(activeTitle()));
        when(bookCopyRepository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));

        BookCopy copy = catalogService.addCopy(1L, " BC-1 ", " A-1 ");

        assertThat(copy.getBarcode()).isEqualTo("BC-1");
        assertThat(copy.getShelfLocation()).isEqualTo("A-1");
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void addCopyRefusesUsedBarcode() {
        when(titleRepository.findById(1L)).thenReturn(Optional.of(activeTitle()));
        when(bookCopyRepository.existsByBarcode("BC-1")).thenReturn(true);

        assertThatThrownBy(() -> catalogService.addCopy(1L, "BC-1", "A-1"))
                .isInstanceOf(DuplicateBarcodeException.class);
        verify(bookCopyRepository, never()).saveAndFlush(any());
    }

    /** Two librarians add the same barcode at the same moment: the check passes, the database refuses. */
    @Test
    void addCopyReportsDuplicateFoundByTheDatabase() {
        when(titleRepository.findById(1L)).thenReturn(Optional.of(activeTitle()));
        when(bookCopyRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> catalogService.addCopy(1L, "BC-1", "A-1"))
                .isInstanceOf(DuplicateBarcodeException.class);
    }

    @Test
    void addCopyRefusesUnknownAndInactiveTitles() {
        Title inactive = activeTitle();
        inactive.deactivate();
        when(titleRepository.findById(1L)).thenReturn(Optional.empty());
        when(titleRepository.findById(2L)).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> catalogService.addCopy(1L, "BC-1", "A-1")).isInstanceOf(TitleNotFoundException.class);
        assertThatThrownBy(() -> catalogService.addCopy(2L, "BC-1", "A-1")).isInstanceOf(TitleNotFoundException.class);
    }

    @Test
    void changeCopyStatusRefusesCopyThatIsNotOnThisTitle() {
        when(titleRepository.findWithDetailsById(1L)).thenReturn(Optional.of(activeTitle()));

        assertThatThrownBy(() -> catalogService.changeCopyStatus(1L, 9L, CopyStatus.LOST))
                .isInstanceOf(CopyNotFoundException.class);
    }

    @Test
    void isbnSearchUsesTheStoredFormat() {
        catalogService.searchTitles(new SearchCriteria(SearchType.ISBN, "0-306-40615-2"));

        verify(titleRepository).searchActiveWithAvailability("ISBN", "9780306406157");
    }

    private static Title activeTitle() {
        return new Title("9780306406157", "Test title", List.of(new Author("Test author")), "Publisher", 2026,
                new Category("Test"), null, BigDecimal.TEN);
    }
}
