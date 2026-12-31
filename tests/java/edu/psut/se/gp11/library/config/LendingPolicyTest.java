package edu.psut.se.gp11.library.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Unit test: the due date uses the loan period of the policy (FR-14, BR-01). */
class LendingPolicyTest {

    @Test
    void dueDateIsTheStartPlusTheLoanPeriod() {
        LendingPolicy policy = new LendingPolicy();
        ReflectionTestUtils.setField(policy, "loanPeriodDays", 14);

        assertThat(policy.dueDateFrom(LocalDate.of(2026, 12, 31))).isEqualTo(LocalDate.of(2027, 1, 14));
    }
}
