package edu.psut.se.gp11.library.member;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;

import edu.psut.se.gp11.library.security.UserAccount;

/** Registered borrower (FR-07). The email is stored only in the {@link UserAccount}. */
@Entity
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String memberNumber;

    private String fullName;

    private String phone;

    private LocalDate membershipExpiry;

    private boolean suspended;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_account_id")
    private UserAccount userAccount;

    protected Member() {
        // required by JPA
    }

    public Member(String memberNumber, String fullName, String phone, LocalDate membershipExpiry,
            UserAccount userAccount) {
        this.memberNumber = memberNumber;
        this.membershipExpiry = membershipExpiry;
        this.userAccount = userAccount;
        update(fullName, phone);
    }

    public final void update(String fullName, String phone) {
        this.fullName = fullName;
        this.phone = phone;
    }

    /** The membership is still valid on its expiry date. */
    public boolean isMembershipValid(LocalDate today) {
        return !today.isAfter(membershipExpiry);
    }

    /** BR-07: a suspended or expired member cannot borrow, renew or reserve (used from v0.3.0). */
    public boolean isEligibleToBorrow(LocalDate today) {
        return !suspended && isMembershipValid(today);
    }

    public void suspend() {
        suspended = true;
    }

    public void reactivate() {
        suspended = false;
    }

    public void renewMembership(LocalDate newExpiry) {
        membershipExpiry = newExpiry;
    }

    public Long getId() {
        return id;
    }

    public String getMemberNumber() {
        return memberNumber;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public LocalDate getMembershipExpiry() {
        return membershipExpiry;
    }

    public boolean isSuspended() {
        return suspended;
    }

    public UserAccount getUserAccount() {
        return userAccount;
    }
}
