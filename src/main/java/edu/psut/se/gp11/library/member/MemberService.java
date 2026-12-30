package edu.psut.se.gp11.library.member;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.psut.se.gp11.library.security.NewAccount;
import edu.psut.se.gp11.library.security.Role;
import edu.psut.se.gp11.library.security.UserAccountService;

/** Member use cases UC-05, UC-06 and UC-08 (FR-07, FR-08, FR-10). */
@Service
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository memberRepository;
    private final UserAccountService userAccountService;

    public MemberService(MemberRepository memberRepository, UserAccountService userAccountService) {
        this.memberRepository = memberRepository;
        this.userAccountService = userAccountService;
    }

    /** FR-07, see uml/seq-member-register.puml. Account and member are saved together or not at all. */
    @Transactional
    public RegisteredMember registerMember(RegisterMemberForm form) {
        NewAccount newAccount = userAccountService.createAccount(form.getEmail(), Role.MEMBER);
        String memberNumber = "M-%06d".formatted(memberRepository.nextMemberNumber());
        Member member = memberRepository.save(new Member(memberNumber, form.getFullName().strip(), form.getPhone(),
                form.getMembershipExpiry(), newAccount.account()));
        return new RegisteredMember(member, newAccount.temporaryPassword());
    }

    public Member getMember(Long memberId) {
        return memberRepository.findWithAccountById(memberId).orElseThrow(MemberNotFoundException::new);
    }

    /** FR-10 */
    public List<Member> searchMembers(String term) {
        return memberRepository.search(term.strip());
    }

    /** FR-08: edit */
    @Transactional
    public void updateMember(Long memberId, MemberForm form) {
        Member member = getMember(memberId);
        member.update(form.getFullName().strip(), form.getPhone());
        userAccountService.changeEmail(member.getUserAccount().getId(), form.getEmail());
    }

    /** FR-08: renew the membership */
    @Transactional
    public void renewMembership(Long memberId, LocalDate newExpiry) {
        Member member = getMember(memberId);
        if (newExpiry == null || !newExpiry.isAfter(LocalDate.now())
                || !newExpiry.isAfter(member.getMembershipExpiry())) {
            throw new MemberRuleException("The new expiry date must be in the future and after the current one");
        }
        member.renewMembership(newExpiry);
    }

    /** FR-08 */
    @Transactional
    public void suspendMember(Long memberId) {
        getMember(memberId).suspend();
    }

    /** FR-08 */
    @Transactional
    public void reactivateMember(Long memberId) {
        getMember(memberId).reactivate();
    }
}
