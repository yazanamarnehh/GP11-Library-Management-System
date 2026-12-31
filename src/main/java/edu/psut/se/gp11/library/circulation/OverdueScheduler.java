package edu.psut.se.gp11.library.circulation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * UC-16 (FR-18): marks late loans as OVERDUE every day at 00:05. It also runs once when the application has started,
 * because the computer may have been off at that time.
 */
@Component
public class OverdueScheduler {

    private static final Logger log = LoggerFactory.getLogger(OverdueScheduler.class);

    private final LoanService loanService;

    public OverdueScheduler(LoanService loanService) {
        this.loanService = loanService;
    }

    /** The cron fields are: second, minute, hour, day of month, month, day of week. */
    @Scheduled(cron = "0 5 0 * * *")
    @EventListener(ApplicationReadyEvent.class)
    public void markOverdueLoans() {
        log.info("Overdue check: {} loans marked as overdue", loanService.markOverdueLoans());
    }
}
