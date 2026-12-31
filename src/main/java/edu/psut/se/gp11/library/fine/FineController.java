package edu.psut.se.gp11.library.fine;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import edu.psut.se.gp11.library.member.MemberNotFoundException;
import edu.psut.se.gp11.library.member.MemberService;
import edu.psut.se.gp11.library.security.LoginUser;

/** Fine pages (FR-29, FR-30). SecurityConfig decides which role opens which address. */
@Controller
public class FineController {

    private final FineService fineService;
    private final MemberService memberService;

    public FineController(FineService fineService, MemberService memberService) {
        this.fineService = fineService;
        this.memberService = memberService;
    }

    /** UC-28. The member comes from the login, never from the address, so nobody sees another member's fines. */
    @GetMapping("/member/fines")
    public String myFines(@AuthenticationPrincipal LoginUser user, Model model) {
        addFines(fineService.getOwnFines(user.getAccountId()), model);
        return "fine/my-fines";
    }

    /** UC-27 */
    @GetMapping("/librarian/members/{memberId}/fines")
    public String memberFines(@PathVariable Long memberId, Model model) {
        model.addAttribute("member", memberService.getMember(memberId));
        addFines(fineService.getFines(memberId), model);
        return "fine/member-fines";
    }

    /** @param memberId the member's fine page, to go back there */
    @PostMapping("/librarian/fines/{fineId}/payments")
    public String recordPayment(@PathVariable Long fineId, @RequestParam Long memberId,
            @RequestParam(defaultValue = "") String amount, @AuthenticationPrincipal LoginUser librarian,
            RedirectAttributes redirect) {
        try {
            fineService.recordPayment(fineId, parseAmount(amount), librarian.getAccountId());
            redirect.addFlashAttribute("message", "Payment recorded");
        } catch (FineRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/librarian/members/" + memberId + "/fines";
    }

    @PostMapping("/librarian/fines/{fineId}/waive")
    public String waive(@PathVariable Long fineId, @RequestParam Long memberId,
            @RequestParam(defaultValue = "") String reason, @AuthenticationPrincipal LoginUser librarian,
            RedirectAttributes redirect) {
        try {
            fineService.waive(fineId, reason, librarian.getAccountId());
            redirect.addFlashAttribute("message", "Fine waived");
        } catch (FineRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/librarian/members/" + memberId + "/fines";
    }

    @ExceptionHandler({MemberNotFoundException.class, FineNotFoundException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(RuntimeException e, Model model) {
        model.addAttribute("error", e.getMessage());
        return "not-found";
    }

    private static BigDecimal parseAmount(String amount) {
        try {
            return new BigDecimal(amount.strip());
        } catch (NumberFormatException e) {
            throw new FineRuleException("Invalid amount");
        }
    }

    private static void addFines(List<Fine> fines, Model model) {
        model.addAttribute("fines", fines);
        model.addAttribute("balance", FineService.total(fines));
    }
}
