package edu.psut.se.gp11.library.security;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Data entered by the administrator to create a staff account (FR-11). */
public class StaffAccountForm {

    @NotBlank(message = "Email is required")
    @Email(message = "Email is not valid")
    @Size(max = 150, message = "Email is too long (at most 150 characters)")
    private String email;

    @NotNull(message = "Role is required")
    private Role role = Role.LIBRARIAN;

    /** Members are registered by a librarian (FR-07), never here. */
    @AssertTrue(message = "Choose LIBRARIAN or ADMIN")
    public boolean isStaffRole() {
        return role != Role.MEMBER;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
