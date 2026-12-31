package edu.psut.se.gp11.library.member;

import java.time.LocalDate;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import org.springframework.format.annotation.DateTimeFormat;

/** Registration also needs the expiry date (FR-07). Later it is changed by renewing the membership. */
public class RegisterMemberForm extends MemberForm {

    @NotNull(message = "Membership expiry date is required")
    @Future(message = "The expiry date must be in the future")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate membershipExpiry;

    public LocalDate getMembershipExpiry() {
        return membershipExpiry;
    }

    public void setMembershipExpiry(LocalDate membershipExpiry) {
        this.membershipExpiry = membershipExpiry;
    }
}
