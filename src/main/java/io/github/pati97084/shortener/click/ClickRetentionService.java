package io.github.pati97084.shortener.click;

import io.github.pati97084.shortener.config.ShortenerProperties;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deletes individual click records older than the retention window. Lifetime totals on
 * the links themselves ({@code click_count}) are kept.
 */
@Service
public class ClickRetentionService {

    private final ClickEventRepository clicks;
    private final ShortenerProperties properties;
    private final Clock clock;

    public ClickRetentionService(ClickEventRepository clicks, ShortenerProperties properties, Clock clock) {
        this.clicks = clicks;
        this.properties = properties;
        this.clock = clock;
    }

    /** Returns the number of click records deleted. */
    @Transactional
    public int purge() {
        LocalDate today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        return clicks.deleteOlderThan(today.minusDays(properties.clickRetentionDays()));
    }
}
