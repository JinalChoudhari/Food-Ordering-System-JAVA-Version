package com.foodslot.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.foodslot.service.CleanupService;

/**
 * Replaces the PHP cron job (cron/cleanup_expired_slots.php).
 * Runs on foodslot.cleanup-cron (default: every hour) and can be switched off with foodslot.cleanup-enabled=false.
 */
@Component
@ConditionalOnProperty(name = "foodslot.cleanup-enabled", havingValue = "true", matchIfMissing = true)
public class CleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(CleanupScheduler.class);

    private final CleanupService cleanupService;

    public CleanupScheduler(CleanupService cleanupService) {
        this.cleanupService = cleanupService;
    }

    @Scheduled(cron = "${foodslot.cleanup-cron:0 0 * * * *}")
    public void run() {
        log.info("Cleanup job started");
        try {
            cleanupService.cleanup();
        } catch (RuntimeException ex) {
            log.error("Cleanup job failed", ex);
        }
    }
}
