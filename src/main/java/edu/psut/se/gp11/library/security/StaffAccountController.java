package edu.psut.se.gp11.library.security;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** UC-09 Manage staff accounts (FR-11), only for administrators. */
@Controller
@RequestMapping("/admin/accounts")
public class StaffAccountController {

    private final UserAccountService userAccountService;

    public StaffAccountController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("staffAccountForm", new StaffAccountForm());
        return showAccounts(model);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute StaffAccountForm staffAccountForm, BindingResult errors, Model model,
            RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return showAccounts(model);
        }
        try {
            NewAccount created = userAccountService.createAccount(staffAccountForm.getEmail(), staffAccountForm.getRole());
            redirect.addFlashAttribute("message", "Account created for " + created.account().getEmail());
            redirect.addFlashAttribute("temporaryPassword", created.temporaryPassword());
            return "redirect:/admin/accounts";
        } catch (DuplicateEmailException e) {
            errors.rejectValue("email", "duplicate", e.getMessage());
            return showAccounts(model);
        }
    }

    @PostMapping("/{accountId}/disable")
    public String disable(@PathVariable Long accountId, @AuthenticationPrincipal LoginUser admin,
            RedirectAttributes redirect) {
        try {
            userAccountService.disableStaffAccount(accountId, admin.getAccountId());
            redirect.addFlashAttribute("message", "Account disabled");
        } catch (AccountRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/accounts";
    }

    @PostMapping("/{accountId}/enable")
    public String enable(@PathVariable Long accountId, RedirectAttributes redirect) {
        userAccountService.enableStaffAccount(accountId);
        redirect.addFlashAttribute("message", "Account enabled");
        return "redirect:/admin/accounts";
    }

    @ExceptionHandler(AccountNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(AccountNotFoundException e, Model model) {
        model.addAttribute("error", e.getMessage());
        return "not-found";
    }

    private String showAccounts(Model model) {
        model.addAttribute("accounts", userAccountService.getStaffAccounts());
        model.addAttribute("roles", List.of(Role.LIBRARIAN, Role.ADMIN));
        return "security/accounts";
    }
}
