package com.council.appeal.scheduler;

import com.council.appeal.service.AppealSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Sync job. Spec: every 5 minutes.
 * Override without recompiling: --app.sync.cron="0 * * * * *"
 */
@Component
public class AppealSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(AppealSyncScheduler.class);

    private final AppealSyncService appealSyncService;

    public AppealSyncScheduler(AppealSyncService appealSyncService) {
        this.appealSyncService = appealSyncService;
    }

    @Scheduled(cron = "${app.sync.cron:0 */5 * * * *}")
    public void syncAppeals() {
        log.info("=== SYNC JOB START ===");
        try {
            int synced = appealSyncService.syncNewAppeals();
            log.info("=== SYNC JOB DONE: {} appeal(s) copied to intranet_db ===", synced);
        } catch (Exception e) {
            log.error("Sync job failed", e);
        }
    }
}
