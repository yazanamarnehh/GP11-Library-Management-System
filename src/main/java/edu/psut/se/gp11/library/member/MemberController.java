package edu.psut.se.gp11.library.member;

import java.time.LocalDate;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import edu.psut.se.gp11.library.security.DuplicateEmailException;

/** Member pages for the librarian (FR-07, FR-08, FR-10). */
@Controller
@RequestMapping("/librarian/members")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    /** UC-08. Without a search term parameter the empty search page is shown. */
    @GetMapping
    public String search(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("q", q);
        model.addAttribute("today", LocalDate.now());
        if (q != null && q.isBlank()) {
            model.addAttribute("error", "Please enter a search term");
        } else if (q != null) {
            model.addAttribute("members", memberService.searchMembers(q));
        }
        return "member/search";
    }

    @GetMapping("/{memberId}")
    public String details(@PathVariable Long memberId, Model model) {
        model.addAttribute("member", memberService.getMember(memberId));
        model.addAttribute("today", LocalDate.now());
        return "member/details";
    }

    // ---------- Register (UC-05) ----------

    @GetMapping("/new")
    public String newMember(Model model) {
        model.addAttribute("memberForm", new RegisterMemberForm());
        return "member/form";
    }

    @PostMapping
    public String register(@Valid @ModelAttribute("memberForm") RegisterMemberForm form, BindingResult errors,
            RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return "member/form";
        }
        try {
            RegisteredMember registered = memberService.registerMember(form);
            redirect.addFlashAttribute("message", "Member registered");
            redirect.addFlashAttribute("temporaryPassword", registered.temporaryPassword());
            return "redirect:/librarian/members/" + registered.member().getId();
        } catch (DuplicateEmailException e) {
            errors.rejectValue("email", "duplicate", e.getMessage());
            return "member/form";
        }
    }

    // ---------- Manage (UC-06) ----------

    @GetMapping("/{memberId}/edit")
    public String edit(@PathVariable Long memberId, Model model) {
        model.addAttribute("memberForm", MemberForm.from(memberService.getMember(memberId)));
        model.addAttribute("memberId", memberId);
        return "member/form";
    }

    @PostMapping("/{memberId}")
    public String update(@PathVariable Long memberId, @Valid @ModelAttribute("memberForm") MemberForm form,
            BindingResult errors, Model model, RedirectAttributes redirect) {
        model.addAttribute("memberId", memberId);
        if (errors.hasErrors()) {
            return "member/form";
        }
        try {
            memberService.updateMember(memberId, form);
        } catch (DuplicateEmailException e) {
            errors.rejectValue("email", "duplicate", e.getMessage());
            return "member/form";
        }
        return backToDetails(memberId, "Member updated", redirect);
    }

    @PostMapping("/{memberId}/renew")
    public String renew(@PathVariable Long memberId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newExpiry,
            RedirectAttributes redirect) {
        try {
            memberService.renewMembership(memberId, newExpiry);
        } catch (MemberRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/librarian/members/" + memberId;
        }
        return backToDetails(memberId, "Membership renewed", redirect);
    }

    @PostMapping("/{memberId}/suspend")
    public String suspend(@PathVariable Long memberId, RedirectAttributes redirect) {
        memberService.suspendMember(memberId);
        return backToDetails(memberId, "Member suspended", redirect);
    }

    @PostMapping("/{memberId}/reactivate")
    public String reactivate(@PathVariable Long memberId, RedirectAttributes redirect) {
        memberService.reactivateMember(memberId);
        return backToDetails(memberId, "Member reactivated", redirect);
    }

    @ExceptionHandler(MemberNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(MemberNotFoundException e, Model model) {
        model.addAttribute("error", e.getMessage());
        return "not-found";
    }

    private static String backToDetails(Long memberId, String message, RedirectAttributes redirect) {
        redirect.addFlashAttribute("message", message);
        return "redirect:/librarian/members/" + memberId;
    }
}
