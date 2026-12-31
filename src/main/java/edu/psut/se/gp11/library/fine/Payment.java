package edu.psut.se.gp11.library.fine;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import edu.psut.se.gp11.library.security.UserAccount;

/** A simulated payment of a fine (FR-29, assumption A4). Created only by Fine.applyPayment(). */
@Entity
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fine_id")
    private Fine fine;

    private BigDecimal amount;

    /** Who received the money and when (NFR-09). */
    private LocalDateTime paidAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by")
    private UserAccount recordedBy;

    protected Payment() {
        // required by JPA
    }

    Payment(Fine fine, BigDecimal amount, UserAccount recordedBy) {
        this.fine = fine;
        this.amount = amount;
        this.recordedBy = recordedBy;
        this.paidAt = LocalDateTime.now();
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public UserAccount getRecordedBy() {
        return recordedBy;
    }
}
