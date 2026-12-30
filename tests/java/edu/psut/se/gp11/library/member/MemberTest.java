package edu.psut.se.gp11.library.member;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/** Unit test: membership validity and eligibility (FR-08, BR-07). */
class MemberTest {

    private static final LocalDate EXPIRY = LocalDate.of(2027, 1, 31);

    private final Member member = new Member("M-000001", "Lina", null, EXPIRY, null);

    @Test
    void membershipIsValidUntilTheEndOfTheExpiryDate() {
        assertThat(member.isMembershipValid(EXPIRY.minusDays(1))).isTrue();
        assertThat(member.isMembershipValid(EXPIRY)).isTrue();
        assertThat(member.isMembershipValid(EXPIRY.plusDays(1))).isFalse();
    }

    @Test
    void suspendedOrExpiredMemberIsNotEligible() {
        assertThat(member.isEligibleToBorrow(EXPIRY)).isTrue();
        assertThat(member.isEligibleToBorrow(EXPIRY.plusDays(1))).isFalse();

        member.suspend();
        assertThat(member.isEligibleToBorrow(EXPIRY)).isFalse();

        member.reactivate();
        assertThat(member.isEligibleToBorrow(EXPIRY)).isTrue();
    }
}
