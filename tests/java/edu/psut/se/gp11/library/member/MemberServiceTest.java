package edu.psut.se.gp11.library.member;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/** Unit test: the reason shown when BR-07 refuses a member (FR-13). */
class MemberServiceTest {

    private static final LocalDate EXPIRY = LocalDate.of(2026, 12, 31);

    private final MemberService memberService = new MemberService(null, null);
    private final Member member = new Member("M-000001", "Lina", null, EXPIRY, null);

    @Test
    void memberIsEligibleOnTheExpiryDateButNotAfterIt() {
        assertThatCode(() -> memberService.requireEligible(member, EXPIRY)).doesNotThrowAnyException();
        assertThatThrownBy(() -> memberService.requireEligible(member, EXPIRY.plusDays(1)))
                .isInstanceOf(MemberRuleException.class)
                .hasMessage("Membership expired on 2026-12-31");
    }

    @Test
    void suspendedMemberIsRefused() {
        member.suspend();

        assertThatThrownBy(() -> memberService.requireEligible(member, EXPIRY))
                .isInstanceOf(MemberRuleException.class)
                .hasMessage("Member is suspended");
    }
}
