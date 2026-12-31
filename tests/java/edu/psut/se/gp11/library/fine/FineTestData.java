package edu.psut.se.gp11.library.fine;

import java.math.BigDecimal;
import java.time.LocalDate;

import edu.psut.se.gp11.library.catalog.CatalogService;
import edu.psut.se.gp11.library.catalog.TitleForm;
import edu.psut.se.gp11.library.member.Member;
import edu.psut.se.gp11.library.member.MemberService;
import edu.psut.se.gp11.library.member.RegisterMemberForm;

/** The members and the title that the fine tests need. The replacement price of the title is 10 JOD. */
final class FineTestData {

    private FineTestData() {
    }

    static void title(CatalogService catalogService, String... barcodes) {
        TitleForm form = new TitleForm();
        form.setIsbn("9780306406157");
        form.setTitle("Java Basics");
        form.setAuthors("Fine Author");
        form.setPublisher("Demo Press");
        form.setPublicationYear(2026);
        form.setCategory("Fine tests");
        form.setReplacementPrice(BigDecimal.TEN);
        Long titleId = catalogService.addTitle(form).getId();
        for (String barcode : barcodes) {
            catalogService.addCopy(titleId, barcode, "A-1");
        }
    }

    static Member member(MemberService memberService, String name, String email) {
        RegisterMemberForm form = new RegisterMemberForm();
        form.setFullName(name);
        form.setEmail(email);
        form.setMembershipExpiry(LocalDate.now().plusYears(1));
        return memberService.registerMember(form).member();
    }
}
