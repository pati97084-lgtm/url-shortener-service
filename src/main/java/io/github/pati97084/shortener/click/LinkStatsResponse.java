package io.github.pati97084.shortener.click;

import java.time.LocalDate;
import java.util.List;

/**
 * @param totalClicks all clicks since the link was created
 * @param clicksInPeriod clicks between {@code from} and {@code to}, inclusive
 * @param daily one entry per day in the period, including days without clicks
 */
public record LinkStatsResponse(
        String code,
        long totalClicks,
        long clicksInPeriod,
        LocalDate from,
        LocalDate to,
        List<DailyClicks> daily,
        List<CountByKey> referrers,
        List<CountByKey> browsers,
        List<CountByKey> devices,
        List<CountByKey> countries) {
}
