package edu.psut.se.gp11.library.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.util.ReflectionTestUtils;

/** Unit test: due dates use the loan and renewal periods of the policy (FR-14, FR-21, BR-01, BR-03), and the overdue fine (FR-27, BR-04). */
class LendingPolicyTest {

    @Test
    void dueDateIsTheStartPlusTheLoanPeriod() {
        LendingPolicy policy = new LendingPolicy();
        ReflectionTestUtils.setField(policy, "loanPeriodDays", 14);

        assertThat(policy.dueDateFrom(LocalDate.of(2026, 12, 31))).isEqualTo(LocalDate.of(2027, 1, 14));
    }

    /** 0.250 per day, capped at a price of 10. */
    @ParameterizedTest
    @CsvSource({"0, 0", "1, 0.250", "39, 9.750", "40, 10", "41, 10"})
    void overdueFineGrowsByTheDayUpToTheCap(int daysLate, BigDecimal expected) {
        LendingPolicy policy = new LendingPolicy();
        ReflectionTestUtils.setField(policy, "finePerDay", new BigDecimal("0.250"));

        assertThat(policy.overdueFine(daysLate, BigDecimal.TEN)).isEqualByComparingTo(expected);
    }

    @Test
    void renewedDueDateIsTheRenewalDatePlusTheRenewalPeriod() {
        LendingPolicy policy = new LendingPolicy();
        ReflectionTestUtils.setField(policy, "renewalPeriodDays", 14);

        assertThat(policy.renewedDueDateFrom(LocalDate.of(2026, 12, 31))).isEqualTo(LocalDate.of(2027, 1, 14));
    }
}
