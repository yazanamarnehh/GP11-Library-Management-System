package edu.psut.se.gp11.library.security;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Pages for a user's own account. Spring Security itself handles POST /login and POST /logout. */
@Controller
public class AccountController {

    private final UserAccountService userAccountService;

    public AccountController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    /** UC-07 */
    @GetMapping("/login")
    public String login() {
        return "security/login";
    }

    /** UC-10 */
    @GetMapping("/account/password")
    public String passwordPage(Model model) {
        model.addAttribute("passwordForm", new PasswordForm());
        return "security/password";
    }

    @PostMapping("/account/password")
    public String changePassword(@Valid @ModelAttribute PasswordForm passwordForm, BindingResult errors,
            @AuthenticationPrincipal LoginUser user, HttpSession session, Model model,
            RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return "security/password";
        }
        if (!passwordForm.getNewPassword().equals(passwordForm.getRepeatedPassword())) {
            errors.rejectValue("repeatedPassword", "different", "The new passwords do not match");
            return "security/password";
        }
        try {
            userAccountService.changePassword(user.getAccountId(), passwordForm.getCurrentPassword(),
                    passwordForm.getNewPassword(), session.getId());
        } catch (AccountRuleException e) {
            model.addAttribute("error", e.getMessage());
            return "security/password";
        }
        redirect.addFlashAttribute("message", "Password changed. Other devices are logged out.");
        return "redirect:/account/password";
    }
}
