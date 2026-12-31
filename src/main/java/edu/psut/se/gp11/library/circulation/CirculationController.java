package edu.psut.se.gp11.library.circulation;

import java.time.LocalDate;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import edu.psut.se.gp11.library.catalog.CatalogRuleException;
import edu.psut.se.gp11.library.catalog.CopyNotFoundException;
import edu.psut.se.gp11.library.member.MemberNotFoundException;
import edu.psut.se.gp11.library.member.MemberRuleException;
import edu.psut.se.gp11.library.member.MemberService;
import edu.psut.se.gp11.library.security.LoginUser;

/** Checkout desk and loan lists (FR-13 to FR-16). SecurityConfig decides which role opens which address. */
@Controller
public class CirculationController {

    private final LoanService loanService;
    private final MemberService memberService;

    public CirculationController(LoanService loanService, MemberService memberService) {
        this.loanService = loanService;
        this.memberService = memberService;
    }

    // ---------- Check out (UC-11) ----------

    /** @param memberNumber fills in the form: after a checkout, or when opened from the member's page */
    @GetMapping("/librarian/checkout")
    public String checkoutPage(@RequestParam(required = false) String memberNumber, Model model) {
        CheckoutForm form = new CheckoutForm();
        form.setMemberNumber(memberNumber);
        model.addAttribute("checkoutForm", form);
        return "circulation/checkout";
    }

    @PostMapping("/librarian/checkout")
    public String checkOut(@Valid @ModelAttribute CheckoutForm checkoutForm, BindingResult errors,
            @AuthenticationPrincipal LoginUser librarian, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return "circulation/checkout";
        }
        try {
            Loan loan = loanService.checkOut(checkoutForm.getMemberNumber(), checkoutForm.getBarcode(),
                    librarian.getAccountId());
            redirect.addFlashAttribute("message", "Checked out \"" + loan.getCopy().getTitle().getTitle() + "\" to "
                    + loan.getMember().getFullName() + ", due " + loan.getDueDate());
            redirect.addAttribute("memberNumber", loan.getMember().getMemberNumber());
            return "redirect:/librarian/checkout";
        } catch (MemberNotFoundException | MemberRuleException | CopyNotFoundException | CatalogRuleException
                | LoanRuleException e) {
            model.addAttribute("error", e.getMessage());
            return "circulation/checkout";
        }
    }

    // ---------- Loan lists ----------

    /** UC-13. The member comes from the login, never from the address, so nobody sees another member's loans. */
    @GetMapping("/member/loans")
    public String myLoans(@AuthenticationPrincipal LoginUser user, Model model) {
        model.addAttribute("loans", loanService.getOwnActiveLoans(user.getAccountId()));
        model.addAttribute("today", LocalDate.now());
        return "circulation/my-loans";
    }

    /** UC-14 */
    @GetMapping("/librarian/members/{memberId}/loans")
    public String memberLoans(@PathVariable Long memberId, Model model) {
        model.addAttribute("member", memberService.getMember(memberId));
        model.addAttribute("loans", loanService.getActiveLoans(memberId));
        model.addAttribute("today", LocalDate.now());
        return "circulation/member-loans";
    }

    @ExceptionHandler(MemberNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(MemberNotFoundException e, Model model) {
        model.addAttribute("error", e.getMessage());
        return "not-found";
    }
}
