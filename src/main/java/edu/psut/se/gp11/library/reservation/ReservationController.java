package edu.psut.se.gp11.library.reservation;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import edu.psut.se.gp11.library.catalog.TitleNotFoundException;
import edu.psut.se.gp11.library.member.MemberNotFoundException;
import edu.psut.se.gp11.library.member.MemberRuleException;
import edu.psut.se.gp11.library.security.LoginUser;

/** Reservation pages of the member (FR-22, FR-25). The member always comes from the login, never from the form. */
@Controller
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping("/member/reservations")
    public String myReservations(@AuthenticationPrincipal LoginUser user, Model model) {
        model.addAttribute("reservations", reservationService.getOwnReservations(user.getAccountId()));
        return "reservation/my-reservations";
    }

    @PostMapping("/member/titles/{titleId}/reserve")
    public String reserve(@PathVariable Long titleId, @AuthenticationPrincipal LoginUser user,
            RedirectAttributes redirect) {
        try {
            Reservation reservation = reservationService.reserve(titleId, user.getAccountId());
            redirect.addFlashAttribute("message", "Reserved \"" + reservation.getTitle().getTitle() + "\"");
            return "redirect:/member/reservations";
        } catch (MemberRuleException | ReservationRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/catalog/titles/" + titleId;
        }
    }

    @PostMapping("/member/reservations/{reservationId}/cancel")
    public String cancel(@PathVariable Long reservationId, @AuthenticationPrincipal LoginUser user,
            RedirectAttributes redirect) {
        try {
            reservationService.cancelOwn(reservationId, user.getAccountId());
            redirect.addFlashAttribute("message", "Reservation cancelled");
        } catch (ReservationRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/member/reservations";
    }

    @ExceptionHandler({TitleNotFoundException.class, MemberNotFoundException.class,
            ReservationNotFoundException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(RuntimeException e, Model model) {
        model.addAttribute("error", e.getMessage());
        return "not-found";
    }
}
