package edu.psut.se.gp11.library.config;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/**
 * The numbers used by the business rules, stored in the only row of the table lending_policy.
 * The V4 migration inserts the starting values; the administrator can change them from v0.8.0 (FR-34).
 */
@Entity
public class LendingPolicy {

    static final Short ID = 1;

    @Id
    private Short id;

    /** BR-01 */
    private int loanPeriodDays;

    /** BR-02 */
    private int maxActiveLoans;

    /** BR-03 */
    private int maxRenewals;

    /** BR-03 */
    private int renewalPeriodDays;

    /** BR-04 */
    private BigDecimal finePerDay;

    /** BR-05 */
    private BigDecimal fineBlockThreshold;

    /** BR-06 */
    private int holdPeriodDays;

    /** BR-09 */
    private int maxActiveReservations;

    /** BR-10 */
    private int dueSoonDays;

    protected LendingPolicy() {
        // required by JPA
    }

    /** BR-01 */
    public LocalDate dueDateFrom(LocalDate start) {
        return start.plusDays(loanPeriodDays);
    }

    /** BR-03 */
    public LocalDate renewedDueDateFrom(LocalDate renewalDate) {
        return renewalDate.plusDays(renewalPeriodDays);
    }

    /** BR-04: the fine per day late, but never more than the cap, which is the replacement price of the title. */
    public BigDecimal overdueFine(int daysLate, BigDecimal cap) {
        return finePerDay.multiply(BigDecimal.valueOf(Math.max(daysLate, 0))).min(cap);
    }

    public int getLoanPeriodDays() {
        return loanPeriodDays;
    }

    public int getMaxActiveLoans() {
        return maxActiveLoans;
    }

    public int getMaxRenewals() {
        return maxRenewals;
    }

    public int getRenewalPeriodDays() {
        return renewalPeriodDays;
    }

    public BigDecimal getFinePerDay() {
        return finePerDay;
    }

    public BigDecimal getFineBlockThreshold() {
        return fineBlockThreshold;
    }

    public int getHoldPeriodDays() {
        return holdPeriodDays;
    }

    public int getMaxActiveReservations() {
        return maxActiveReservations;
    }

    public int getDueSoonDays() {
        return dueSoonDays;
    }
}
