package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import edu.psut.se.gp11.library.catalog.BookCopy;
import edu.psut.se.gp11.library.catalog.CatalogService;
import edu.psut.se.gp11.library.config.LendingPolicy;
import edu.psut.se.gp11.library.config.LendingPolicyService;
import edu.psut.se.gp11.library.fine.FineService;
import edu.psut.se.gp11.library.member.MemberService;
import edu.psut.se.gp11.library.reservation.ReservationService;
import edu.psut.se.gp11.library.security.UserAccountService;

/** Unit test: the reason shown when only the database index stops a second loan (NFR-03). */
@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock
    private LoanRepository loanRepository;
    @Mock
    private EligibilityService eligibilityService;
    @Mock
    private MemberService memberService;
    @Mock
    private CatalogService catalogService;
    @Mock
    private LendingPolicyService lendingPolicyService;
    @Mock
    private UserAccountService userAccountService;
    @Mock
    private FineService fineService;
    @Mock
    private ReservationService reservationService;
    @InjectMocks
    private LoanService loanService;

    @Test
    void loanRefusedByTheIndexIsReportedAsNotAvailable() {
        when(lendingPolicyService.getPolicy()).thenReturn(mock(LendingPolicy.class));
        when(catalogService.lockCopy("B-1")).thenReturn(mock(BookCopy.class));
        when(loanRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("uq_loan_active_copy"));

        assertThatThrownBy(() -> loanService.checkOut("M-000001", "B-1", 1L))
                .isInstanceOf(LoanRuleException.class)
                .hasMessage("Copy is not available for loan");
    }
}
