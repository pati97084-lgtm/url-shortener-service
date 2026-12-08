package io.github.pati97084.shortener.click;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "shortener.retention", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ClickRetentionJob {

    private static final Logger log = LoggerFactory.getLogger(ClickRetentionJob.class);

    private final ClickRetentionService retentionService;

    public ClickRetentionJob(ClickRetentionService retentionService) {
        this.retentionService = retentionService;
    }

    @Scheduled(cron = "${shortener.retention.cron:0 30 3 * * *}", zone = "UTC")
    public void run() {
        int deleted = retentionService.purge();
        if (deleted > 0) {
            log.info("Deleted {} click record(s) past the retention window", deleted);
        }
    }
}
