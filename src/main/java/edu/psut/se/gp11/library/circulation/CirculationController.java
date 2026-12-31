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
import edu.psut.se.gp11.library.fine.FineService;
import edu.psut.se.gp11.library.member.MemberNotFoundException;
import edu.psut.se.gp11.library.member.MemberRuleException;
import edu.psut.se.gp11.library.member.MemberService;
import edu.psut.se.gp11.library.reservation.ReservationRuleException;
import edu.psut.se.gp11.library.reservation.ReservationService;
import edu.psut.se.gp11.library.security.LoginUser;

/** Checkout desk, return desk, loan lists, renewals and overdue loans (FR-13 to FR-21). SecurityConfig decides which role opens which address. */
@Controller
public class CirculationController {

    private final LoanService loanService;
    private final MemberService memberService;
    private final FineService fineService;
    private final ReservationService reservationService;

    public CirculationController(LoanService loanService, MemberService memberService, FineService fineService,
            ReservationService reservationService) {
        this.loanService = loanService;
        this.memberService = memberService;
        this.fineService = fineService;
        this.reservationService = reservationService;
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
                | LoanRuleException | ReservationRuleException e) {
            model.addAttribute("error", e.getMessage());
            return "circulation/checkout";
        }
    }

    // ---------- Return (UC-15) ----------

    @GetMapping("/librarian/return")
    public String returnPage(@ModelAttribute ReturnForm returnForm) {
        return "circulation/return";
    }

    @PostMapping("/librarian/return")
    public String returnCopy(@Valid @ModelAttribute ReturnForm returnForm, BindingResult errors,
            @AuthenticationPrincipal LoginUser librarian, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return "circulation/return";
        }
        try {
            Loan loan = loanService.returnCopy(returnForm.getBarcode(), librarian.getAccountId());
            int daysLate = loan.daysOverdue(loan.getReturnDate());
            redirect.addFlashAttribute("message", "Returned \"" + loan.getCopy().getTitle().getTitle() + "\" from "
                    + loan.getMember().getFullName() + (daysLate > 0 ? ", " + count(daysLate, "day") + " late" : "")
                    + fineText(loan) + holdText(loan));
            return "redirect:/librarian/return";
        } catch (CopyNotFoundException | CatalogRuleException | LoanRuleException e) {
            model.addAttribute("error", e.getMessage());
            return "circulation/return";
        }
    }

    // ---------- Overdue loans (UC-16, UC-17) ----------

    @GetMapping("/librarian/overdue")
    public String overdueLoans(Model model) {
        model.addAttribute("loans", loanService.getOverdueLoans());
        model.addAttribute("today", LocalDate.now());
        return "circulation/overdue";
    }

    /** Runs the daily check now, for example to show it in a demo. */
    @PostMapping("/librarian/overdue/check")
    public String checkOverdueNow(RedirectAttributes redirect) {
        redirect.addFlashAttribute("message", count(loanService.markOverdueLoans(), "loan") + " marked as overdue");
        return "redirect:/librarian/overdue";
    }

    // ---------- Mark lost (UC-18) ----------

    /** @param memberId sent by the member's loan page, to go back there; the overdue list does not send it */
    @PostMapping("/librarian/loans/{loanId}/lost")
    public String markLost(@PathVariable Long loanId, @RequestParam(required = false) Long memberId,
            @AuthenticationPrincipal LoginUser librarian, RedirectAttributes redirect) {
        try {
            Loan loan = loanService.markLost(loanId, librarian.getAccountId());
            redirect.addFlashAttribute("message",
                    "\"" + loan.getCopy().getTitle().getTitle() + "\" marked as lost" + fineText(loan));
        } catch (CatalogRuleException | LoanRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return memberId == null ? "redirect:/librarian/overdue" : "redirect:/librarian/members/" + memberId + "/loans";
    }

    // ---------- Renew (UC-19) ----------

    /** A member renews one of their own loans. Who is renewing comes from the login, never from the form. */
    @PostMapping("/member/loans/{loanId}/renew")
    public String renewOwnLoan(@PathVariable Long loanId, @AuthenticationPrincipal LoginUser user,
            RedirectAttributes redirect) {
        try {
            addRenewedMessage(loanService.renewOwnLoan(loanId, user.getAccountId()), redirect);
        } catch (MemberRuleException | LoanRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/member/loans";
    }

    /** @param memberId the member's loan page, to go back there */
    @PostMapping("/librarian/loans/{loanId}/renew")
    public String renewLoan(@PathVariable Long loanId, @RequestParam Long memberId,
            @AuthenticationPrincipal LoginUser librarian, RedirectAttributes redirect) {
        try {
            addRenewedMessage(loanService.renewLoan(loanId, librarian.getAccountId()), redirect);
        } catch (MemberRuleException | LoanRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/librarian/members/" + memberId + "/loans";
    }

    private static void addRenewedMessage(Loan loan, RedirectAttributes redirect) {
        redirect.addFlashAttribute("message",
                "Renewed \"" + loan.getCopy().getTitle().getTitle() + "\", now due " + loan.getDueDate());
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

    @ExceptionHandler({MemberNotFoundException.class, LoanNotFoundException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(RuntimeException e, Model model) {
        model.addAttribute("error", e.getMessage());
        return "not-found";
    }

    /** ", fine 0.250 JOD", or nothing when the loan has no fine (FR-27, FR-28). */
    private String fineText(Loan loan) {
        return fineService.getFineOfLoan(loan.getId()).map(fine -> ", fine " + fine.getAmount() + " JOD").orElse("");
    }

    /** Tells the librarian to keep the copy at the desk (FR-23), or nothing when nobody is waiting. */
    private String holdText(Loan loan) {
        return reservationService.getHoldOfCopy(loan.getCopy().getId())
                .map(hold -> ". Keep it for " + hold.getMember().getFullName() + " ("
                        + hold.getMember().getMemberNumber() + ") until " + hold.getHoldExpiresAt().toLocalDate())
                .orElse("");
    }

    /** "1 day", "2 days" */
    private static String count(int number, String noun) {
        return number + " " + noun + (number == 1 ? "" : "s");
    }
}
