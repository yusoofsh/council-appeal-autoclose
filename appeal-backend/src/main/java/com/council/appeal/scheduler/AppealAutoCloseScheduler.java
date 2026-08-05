package com.council.appeal.scheduler;

import com.council.appeal.service.AppealAutoCloseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Auto-close job. Spec says daily; the default below is every minute so the
 * demo shows a closure without waiting a day. Production value would be
 * "0 0 2 * * *" (02:00 daily) — see README.
 *
 * Uses cron rather than fixedDelay: fixedDelay measures from the END of the
 * previous run and drifts, which is wrong for a job meant to land on a schedule.
 */
@Component
public class AppealAutoCloseScheduler {

    private static final Logger log = LoggerFactory.getLogger(AppealAutoCloseScheduler.class);

    private final AppealAutoCloseService appealAutoCloseService;

    public AppealAutoCloseScheduler(AppealAutoCloseService appealAutoCloseService) {
        this.appealAutoCloseService = appealAutoCloseService;
    }

    @Scheduled(cron = "${app.autoclose.cron:0 * * * * *}")
    public void autoCloseStaleAppeals() {
        log.info("=== AUTO-CLOSE JOB START ===");
        try {
            int closed = appealAutoCloseService.autoCloseStaleAppeals();
            log.info("=== AUTO-CLOSE JOB DONE: {} appeal(s) closed ===", closed);
        } catch (Exception e) {
            log.error("Auto-close job failed", e);
        }
    }
}
