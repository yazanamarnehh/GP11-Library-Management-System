package edu.psut.se.gp11.library.catalog;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Catalog pages. /catalog/** is public; /librarian/** needs the LIBRARIAN role, see SecurityConfig (NFR-01).
 * After a successful change the browser is redirected, so refreshing the page does not repeat it.
 */
@Controller
public class CatalogController {

    private static final List<CopyStatus> LIBRARIAN_STATUSES =
            List.of(CopyStatus.AVAILABLE, CopyStatus.DAMAGED, CopyStatus.LOST, CopyStatus.WITHDRAWN);

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    // ---------- Public pages ----------

    @GetMapping("/")
    public String home() {
        return "redirect:/catalog/search";
    }

    /** UC-01. Without a search term parameter the empty search page is shown. */
    @GetMapping("/catalog/search")
    public String search(@RequestParam(defaultValue = "KEYWORD") SearchType type,
            @RequestParam(required = false) String q, Model model) {
        model.addAttribute("type", type);
        model.addAttribute("q", q);
        model.addAttribute("types", SearchType.values());
        model.addAttribute("categories", catalogService.getCategoryNames());
        if (q == null) {
            return "catalog/search";
        }
        if (q.isBlank()) {
            model.addAttribute("error", "Please enter a search term");
        } else if (type == SearchType.ISBN && !Isbn.isValid(q)) {
            model.addAttribute("error", "Invalid ISBN");
        } else {
            model.addAttribute("results", catalogService.searchTitles(new SearchCriteria(type, q)));
        }
        return "catalog/search";
    }

    /** UC-02 */
    @GetMapping("/catalog/titles/{titleId}")
    public String titleDetails(@PathVariable Long titleId, Model model) {
        model.addAttribute("copyForm", new CopyForm());
        return showDetails(titleId, model);
    }

    // ---------- Librarian: titles (UC-03) ----------

    @GetMapping("/librarian/titles/new")
    public String newTitle(Model model) {
        model.addAttribute("titleForm", new TitleForm());
        return showTitleForm(null, model);
    }

    @PostMapping("/librarian/titles")
    public String addTitle(@Valid @ModelAttribute TitleForm titleForm, BindingResult errors, Model model,
            RedirectAttributes redirect) {
        rejectInvalidIsbn(titleForm, errors);
        if (errors.hasErrors()) {
            return showTitleForm(null, model);
        }
        try {
            Title title = catalogService.addTitle(titleForm);
            redirect.addFlashAttribute("message", "Title added");
            return "redirect:/catalog/titles/" + title.getId();
        } catch (DuplicateIsbnException e) {
            return showDuplicateIsbn(e, null, errors, model);
        }
    }

    @GetMapping("/librarian/titles/{titleId}/edit")
    public String editTitle(@PathVariable Long titleId, Model model) {
        model.addAttribute("titleForm", TitleForm.from(catalogService.getActiveTitle(titleId)));
        return showTitleForm(titleId, model);
    }

    @PostMapping("/librarian/titles/{titleId}")
    public String updateTitle(@PathVariable Long titleId, @Valid @ModelAttribute TitleForm titleForm,
            BindingResult errors, Model model, RedirectAttributes redirect) {
        rejectInvalidIsbn(titleForm, errors);
        if (errors.hasErrors()) {
            return showTitleForm(titleId, model);
        }
        try {
            catalogService.updateTitle(titleId, titleForm);
            redirect.addFlashAttribute("message", "Title updated");
            return "redirect:/catalog/titles/" + titleId;
        } catch (DuplicateIsbnException e) {
            return showDuplicateIsbn(e, titleId, errors, model);
        }
    }

    @PostMapping("/librarian/titles/{titleId}/deactivate")
    public String deactivateTitle(@PathVariable Long titleId, RedirectAttributes redirect) {
        try {
            catalogService.deactivateTitle(titleId);
            redirect.addFlashAttribute("message", "Title deactivated");
        } catch (CatalogRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/catalog/titles/" + titleId;
    }

    // ---------- Librarian: copies (UC-04) ----------

    @PostMapping("/librarian/titles/{titleId}/copies")
    public String addCopy(@PathVariable Long titleId, @Valid @ModelAttribute CopyForm copyForm,
            BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return showDetails(titleId, model);
        }
        try {
            catalogService.addCopy(titleId, copyForm.getBarcode(), copyForm.getShelfLocation());
            redirect.addFlashAttribute("message", "Copy added");
            return "redirect:/catalog/titles/" + titleId;
        } catch (DuplicateBarcodeException e) {
            errors.rejectValue("barcode", "duplicate", e.getMessage());
            return showDetails(titleId, model);
        }
    }

    @PostMapping("/librarian/titles/{titleId}/copies/{copyId}/status")
    public String changeCopyStatus(@PathVariable Long titleId, @PathVariable Long copyId,
            @RequestParam CopyStatus status, RedirectAttributes redirect) {
        try {
            catalogService.changeCopyStatus(titleId, copyId, status);
            redirect.addFlashAttribute("message", "Copy status changed");
        } catch (CatalogRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/catalog/titles/" + titleId;
    }

    // ---------- Errors and helpers ----------

    @ExceptionHandler({TitleNotFoundException.class, CopyNotFoundException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(RuntimeException e, Model model) {
        model.addAttribute("error", e.getMessage());
        return "not-found";
    }

    private void rejectInvalidIsbn(TitleForm form, BindingResult errors) {
        if (!errors.hasFieldErrors("isbn") && !Isbn.isValid(form.getIsbn())) {
            errors.rejectValue("isbn", "invalid", "Invalid ISBN");
        }
    }

    private String showDuplicateIsbn(DuplicateIsbnException e, Long titleId, BindingResult errors, Model model) {
        errors.rejectValue("isbn", "duplicate", e.getMessage());
        model.addAttribute("existingTitleId", e.getExistingTitleId());
        return showTitleForm(titleId, model);
    }

    /** @param titleId the title being edited, or null for a new title */
    private String showTitleForm(Long titleId, Model model) {
        model.addAttribute("titleId", titleId);
        model.addAttribute("categories", catalogService.getCategoryNames());
        return "catalog/title-form";
    }

    private String showDetails(Long titleId, Model model) {
        model.addAttribute("title", catalogService.getTitle(titleId));
        model.addAttribute("statuses", LIBRARIAN_STATUSES);
        return "catalog/title-details";
    }
}
