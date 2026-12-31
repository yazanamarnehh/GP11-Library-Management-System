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
import edu.psut.se.gp11.library.config.LendingPolicy;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.security.UserAccount;

/**
 * One copy lent to one member (FR-13, FR-14), until it is returned (FR-17) or lost (FR-20). It can be renewed in
 * between (FR-21).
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

    /** Empty until the copy is returned, and for a lost copy. */
    private LocalDate returnDate;

    @Enumerated(EnumType.STRING)
    private LoanStatus status;

    /** Who lent the copy and when (NFR-09). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checked_out_by")
    private UserAccount checkedOutBy;

    private LocalDateTime checkedOutAt;

    /** Who closed the loan and when, also when the copy is lost (NFR-09). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "returned_by")
    private UserAccount returnedBy;

    private LocalDateTime returnedAt;

    private int renewalCount;

    /** Who renewed the loan the last time and when (NFR-09). Empty when it was never renewed. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "last_renewed_by")
    private UserAccount lastRenewedBy;

    private LocalDateTime lastRenewedAt;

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

    /** Late from the day after the due date. Uses the date, so it is right before the daily check has run too. */
    public boolean isOverdue(LocalDate today) {
        return today.isAfter(dueDate);
    }

    /** 0 when the loan is not late (FR-17, FR-19). */
    public int daysOverdue(LocalDate today) {
        return isOverdue(today) ? -daysRemaining(today) : 0;
    }

    /** A returned or lost loan is closed for good (FR-17, FR-20). */
    public boolean isActive() {
        return status == LoanStatus.ACTIVE || status == LoanStatus.OVERDUE;
    }

    /** BR-03 */
    public boolean canRenew(LendingPolicy policy) {
        return isActive() && renewalCount < policy.getMaxRenewals();
    }

    /**
     * FR-21: the new due date counts from today, not from the old due date, so an overdue loan is on time again. The
     * rules about the member are checked before this, by EligibilityService.
     */
    public void renew(LendingPolicy policy, LocalDate today, UserAccount renewedBy) {
        if (!isActive()) {
            throw new LoanRuleException("Only an active or overdue loan can be renewed");
        }
        if (!canRenew(policy)) {
            throw new LoanRuleException("Maximum renewals reached");
        }
        this.dueDate = policy.renewedDueDateFrom(today);
        this.renewalCount++;
        this.status = LoanStatus.ACTIVE;
        this.lastRenewedBy = renewedBy;
        this.lastRenewedAt = LocalDateTime.now();
    }

    /** FR-17 */
    public void close(LocalDate returnDate, UserAccount returnedBy) {
        this.status = LoanStatus.RETURNED;
        this.returnDate = returnDate;
        this.returnedBy = returnedBy;
        this.returnedAt = LocalDateTime.now();
    }

    /** FR-20: there is no return date, because the copy never came back. */
    public void markLost(UserAccount markedBy) {
        this.status = LoanStatus.LOST;
        this.returnedBy = markedBy;
        this.returnedAt = LocalDateTime.now();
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

    public LocalDate getReturnDate() {
        return returnDate;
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

    public UserAccount getReturnedBy() {
        return returnedBy;
    }

    public LocalDateTime getReturnedAt() {
        return returnedAt;
    }

    public int getRenewalCount() {
        return renewalCount;
    }

    public UserAccount getLastRenewedBy() {
        return lastRenewedBy;
    }

    public LocalDateTime getLastRenewedAt() {
        return lastRenewedAt;
    }
}
