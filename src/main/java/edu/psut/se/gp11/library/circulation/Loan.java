package edu.psut.se.gp11.library.circulation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import edu.psut.se.gp11.library.catalog.BookCopy;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.security.UserAccount;

/**
 * One copy lent to one member (FR-13, FR-14). The table also has columns for returns (v0.4.0) and renewals
 * (v0.5.0), which are added to this class in those versions.
 */
@Entity
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "copy_id")
    private BookCopy copy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member member;

    private LocalDate checkoutDate;

    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    private LoanStatus status;

    /** Who lent the copy and when (NFR-09). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checked_out_by")
    private UserAccount checkedOutBy;

    private LocalDateTime checkedOutAt;

    protected Loan() {
        // required by JPA
    }

    public Loan(BookCopy copy, Member member, LocalDate checkoutDate, LocalDate dueDate, UserAccount checkedOutBy) {
        this.copy = copy;
        this.member = member;
        this.checkoutDate = checkoutDate;
        this.dueDate = dueDate;
        this.status = LoanStatus.ACTIVE;
        this.checkedOutBy = checkedOutBy;
        this.checkedOutAt = LocalDateTime.now();
    }

    /** 0 on the due date, and negative when the loan is late (FR-15). */
    public int daysRemaining(LocalDate today) {
        return (int) ChronoUnit.DAYS.between(today, dueDate);
    }

    public Long getId() {
        return id;
    }

    public BookCopy getCopy() {
        return copy;
    }

    public Member getMember() {
        return member;
    }

    public LocalDate getCheckoutDate() {
        return checkoutDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public UserAccount getCheckedOutBy() {
        return checkedOutBy;
    }

    public LocalDateTime getCheckedOutAt() {
        return checkedOutAt;
    }
}
