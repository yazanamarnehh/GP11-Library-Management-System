package edu.psut.se.gp11.library.fine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import edu.psut.se.gp11.library.circulation.Loan;
import edu.psut.se.gp11.library.security.Role;
import edu.psut.se.gp11.library.security.UserAccount;

/** Unit test: paying and waiving a fine, and what is still owed (FR-29, NFR-09). */
class FineTest {

    private final UserAccount librarian = new UserAccount("desk@library.test", "hash", Role.LIBRARIAN);
    private final Fine fine = new Fine(mock(Loan.class), FineType.OVERDUE, new BigDecimal("1.5"), librarian);

    @Test
    void newFineIsUnpaidAndOwedInFull() {
        assertThat(fine.getStatus()).isEqualTo(FineStatus.UNPAID);
        assertThat(fine.outstanding()).isEqualTo(new BigDecimal("1.500"));
        assertThat(fine.getCreatedBy()).isSameAs(librarian);
        assertThat(fine.getCreatedAt()).isNotNull();
    }

    @Test
    void partPaymentsLowerWhatIsOwedUntilTheFineIsPaid() {
        fine.applyPayment(new BigDecimal("1"), librarian);
        assertThat(fine.getStatus()).isEqualTo(FineStatus.UNPAID);
        assertThat(fine.outstanding()).isEqualTo(new BigDecimal("0.500"));

        fine.applyPayment(new BigDecimal("0.500"), librarian);
        assertThat(fine.getStatus()).isEqualTo(FineStatus.PAID);
        assertThat(fine.outstanding()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(fine.getPayments()).hasSize(2)
                .allSatisfy(payment -> assertThat(payment.getRecordedBy()).isSameAs(librarian));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.501", "0.0001"})
    void wrongAmountIsRefused(String amount) {
        assertThatThrownBy(() -> fine.applyPayment(new BigDecimal(amount), librarian))
                .isInstanceOf(FineRuleException.class)
                .hasMessage("Invalid amount");
        assertThat(fine.getPayments()).isEmpty();
    }

    @Test
    void waivedFineOwesNothingAndKeepsItsPayments() {
        fine.applyPayment(BigDecimal.ONE, librarian);
        fine.waive("  Book found  ", librarian);

        assertThat(fine.getStatus()).isEqualTo(FineStatus.WAIVED);
        assertThat(fine.outstanding()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(fine.getWaiveReason()).isEqualTo("Book found");
        assertThat(fine.getWaivedBy()).isSameAs(librarian);
        assertThat(fine.getWaivedAt()).isNotNull();
        assertThat(fine.getPayments()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void waiverWithoutReasonIsRefused(String reason) {
        assertThatThrownBy(() -> fine.waive(reason, librarian)).hasMessage("A waiver needs a reason");
        assertThat(fine.getStatus()).isEqualTo(FineStatus.UNPAID);
    }

    @Test
    void tooLongReasonIsRefused() {
        assertThatThrownBy(() -> fine.waive("x".repeat(256), librarian))
                .hasMessage("A reason can be at most 255 characters");
    }

    @Test
    void paidAndWaivedFinesAreFinal() {
        fine.applyPayment(new BigDecimal("1.5"), librarian);

        assertThatThrownBy(() -> fine.applyPayment(BigDecimal.ONE, librarian))
                .hasMessage("This fine is already paid or waived");
        assertThatThrownBy(() -> fine.waive("Book found", librarian))
                .hasMessage("This fine is already paid or waived");
    }
}
