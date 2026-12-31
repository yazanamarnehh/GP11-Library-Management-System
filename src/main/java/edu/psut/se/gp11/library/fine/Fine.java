package edu.psut.se.gp11.library.fine;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;

import edu.psut.se.gp11.library.circulation.Loan;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.security.UserAccount;

/** Money a member owes for one loan (FR-27, FR-28), until it is paid or waived (FR-29). */
@Entity
public class Fine {

    private static final int REASON_MAX_LENGTH = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** One loan has at most one fine. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id")
    private Loan loan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member member;

    @Enumerated(EnumType.STRING)
    private FineType fineType;

    /** Money always has 3 decimals. */
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private FineStatus status;

    private String waiveReason;

    /** Who created the fine and when (NFR-09). */
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private UserAccount createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "waived_by")
    private UserAccount waivedBy;

    private LocalDateTime waivedAt;

    @OneToMany(mappedBy = "fine", cascade = CascadeType.ALL)
    @OrderBy("paidAt, id")
    private List<Payment> payments = new ArrayList<>();

    protected Fine() {
        // required by JPA
    }

    public Fine(Loan loan, FineType fineType, BigDecimal amount, UserAccount createdBy) {
        this.loan = loan;
        this.member = loan.getMember();
        this.fineType = fineType;
        this.amount = amount.setScale(3, RoundingMode.HALF_UP);
        this.status = FineStatus.UNPAID;
        this.createdBy = createdBy;
        this.createdAt = LocalDateTime.now();
    }

    /** What is still owed. It is calculated, not stored: the amount minus the payments, and nothing when waived. */
    public BigDecimal outstanding() {
        if (status == FineStatus.WAIVED) {
            return BigDecimal.ZERO.setScale(3);
        }
        BigDecimal owed = amount;
        for (Payment payment : payments) {
            owed = owed.subtract(payment.getAmount());
        }
        return owed;
    }

    /** FR-29: a full or part payment. The fine is PAID when nothing is owed any more. */
    public void applyPayment(BigDecimal paid, UserAccount recordedBy) {
        requireUnpaid();
        if (paid == null || paid.signum() <= 0 || paid.compareTo(outstanding()) > 0
                || paid.stripTrailingZeros().scale() > 3) {
            throw new FineRuleException("Invalid amount");
        }
        payments.add(new Payment(this, paid.setScale(3), recordedBy));
        if (outstanding().signum() == 0) {
            status = FineStatus.PAID;
        }
    }

    /** FR-29: nothing more is owed. Payments already made stay recorded. */
    public void waive(String reason, UserAccount waivedBy) {
        requireUnpaid();
        if (reason == null || reason.isBlank()) {
            throw new FineRuleException("A waiver needs a reason");
        }
        if (reason.strip().length() > REASON_MAX_LENGTH) {
            throw new FineRuleException("A reason can be at most " + REASON_MAX_LENGTH + " characters");
        }
        this.status = FineStatus.WAIVED;
        this.waiveReason = reason.strip();
        this.waivedBy = waivedBy;
        this.waivedAt = LocalDateTime.now();
    }

    private void requireUnpaid() {
        if (status != FineStatus.UNPAID) {
            throw new FineRuleException("This fine is already paid or waived");
        }
    }

    public Long getId() {
        return id;
    }

    public Loan getLoan() {
        return loan;
    }

    public Member getMember() {
        return member;
    }

    public FineType getFineType() {
        return fineType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public FineStatus getStatus() {
        return status;
    }

    public String getWaiveReason() {
        return waiveReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public UserAccount getCreatedBy() {
        return createdBy;
    }

    public UserAccount getWaivedBy() {
        return waivedBy;
    }

    public LocalDateTime getWaivedAt() {
        return waivedAt;
    }

    public List<Payment> getPayments() {
        return Collections.unmodifiableList(payments);
    }
}
