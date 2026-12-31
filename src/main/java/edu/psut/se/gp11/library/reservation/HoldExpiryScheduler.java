package edu.psut.se.gp11.library.reservation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** FR-24: ends the holds that were not collected in time, every hour and when the application has started. */
@Component
public class HoldExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(HoldExpiryScheduler.class);

    private final ReservationService reservationService;

    public HoldExpiryScheduler(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /** Each hold has its own transaction, so the locks of one title are free before the next title is locked. */
    @Scheduled(cron = "0 0 * * * *")
    @EventListener(ApplicationReadyEvent.class)
    public void expireHolds() {
        long expired = reservationService.findExpiredHolds().stream().filter(reservationService::expireHold).count();
        log.info("Hold check: {} holds expired", expired);
    }
}
