package edu.psut.se.gp11.library.member;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Member details that can be edited (FR-08). The size limits match the database columns. */
public class MemberForm {

    @NotBlank(message = "Name is required")
    @Size(max = 150, message = "Name is too long (at most 150 characters)")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email is not valid")
    @Size(max = 150, message = "Email is too long (at most 150 characters)")
    private String email;

    @Size(max = 30, message = "Phone is too long (at most 30 characters)")
    private String phone;

    /** Fills the form with an existing member, for the "Edit member" page. */
    public static MemberForm from(Member member) {
        MemberForm form = new MemberForm();
        form.fullName = member.getFullName();
        form.email = member.getUserAccount().getEmail();
        form.phone = member.getPhone();
        return form;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
