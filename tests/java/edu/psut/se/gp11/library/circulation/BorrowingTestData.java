package edu.psut.se.gp11.library.circulation;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.boot.test.context.TestComponent;

import edu.psut.se.gp11.library.catalog.CatalogService;
import edu.psut.se.gp11.library.catalog.TitleForm;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.member.MemberService;
import edu.psut.se.gp11.library.member.RegisterMemberForm;
import edu.psut.se.gp11.library.security.Role;
import edu.psut.se.gp11.library.security.UserAccount;
import edu.psut.se.gp11.library.security.UserAccountService;

/** Creates the titles, members and librarians that the borrowing tests need. */
@TestComponent
public class BorrowingTestData {

    private final CatalogService catalogService;
    private final MemberService memberService;
    private final UserAccountService userAccountService;

    public BorrowingTestData(CatalogService catalogService, MemberService memberService,
            UserAccountService userAccountService) {
        this.catalogService = catalogService;
        this.memberService = memberService;
        this.userAccountService = userAccountService;
    }

    /** @return the title id */
    public Long title(String isbn, String name, String... barcodes) {
        TitleForm form = new TitleForm();
        form.setIsbn(isbn);
        form.setTitle(name);
        form.setAuthors("Borrowing Author");
        form.setPublisher("Demo Press");
        form.setPublicationYear(2026);
        form.setCategory("Borrowing tests");
        form.setReplacementPrice(BigDecimal.TEN);
        Long titleId = catalogService.addTitle(form).getId();
        for (String barcode : barcodes) {
            catalogService.addCopy(titleId, barcode, "A-1");
        }
        return titleId;
    }

    public Member member(String name, String email) {
        RegisterMemberForm form = new RegisterMemberForm();
        form.setFullName(name);
        form.setEmail(email);
        form.setMembershipExpiry(LocalDate.now().plusYears(1));
        return memberService.registerMember(form).member();
    }

    public UserAccount librarian() {
        return userAccountService.createAccount("desk@library.test", Role.LIBRARIAN).account();
    }
}
