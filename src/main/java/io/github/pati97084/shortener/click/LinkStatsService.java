package io.github.pati97084.shortener.click;

import io.github.pati97084.shortener.common.BusinessRuleException;
import io.github.pati97084.shortener.link.LinkService;
import io.github.pati97084.shortener.link.ShortLink;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LinkStatsService {

    static final int MAX_DAYS = 365;
    static final int TOP_ENTRIES = 10;
    static final String DIRECT = "direct";
    static final String UNKNOWN = "unknown";

    private final LinkService linkService;
    private final ClickEventRepository clicks;
    private final Clock clock;

    public LinkStatsService(LinkService linkService, ClickEventRepository clicks, Clock clock) {
        this.linkService = linkService;
        this.clicks = clicks;
        this.clock = clock;
    }

    public LinkStatsResponse stats(Long clientId, String code, int days) {
        if (days < 1 || days > MAX_DAYS) {
            throw new BusinessRuleException("days must be between 1 and " + MAX_DAYS);
        }
        ShortLink link = linkService.requireOwnedLink(clientId, code);
        Long linkId = link.getId();

        LocalDate to = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        LocalDate from = to.minusDays(days - 1L);
        Pageable top = PageRequest.of(0, TOP_ENTRIES);

        return new LinkStatsResponse(
                link.getCode(),
                link.getClickCount(),
                clicks.countByLinkIdAndOccurredOnGreaterThanEqual(linkId, from),
                from,
                to,
                daily(linkId, from, to),
                counts(clicks.referrerCounts(linkId, from, top), DIRECT),
                counts(clicks.browserCounts(linkId, from, top), UNKNOWN),
                counts(clicks.deviceCounts(linkId, from, top), UNKNOWN),
                counts(clicks.countryCounts(linkId, from, top), UNKNOWN));
    }

    private List<DailyClicks> daily(Long linkId, LocalDate from, LocalDate to) {
        Map<LocalDate, Long> byDay = new HashMap<>();
        for (Object[] row : clicks.dailyCounts(linkId, from)) {
            byDay.put((LocalDate) row[0], ((Number) row[1]).longValue());
        }
        return from.datesUntil(to.plusDays(1))
                .map(day -> new DailyClicks(day, byDay.getOrDefault(day, 0L)))
                .toList();
    }

    private static List<CountByKey> counts(List<Object[]> rows, String nullLabel) {
        return rows.stream()
                .map(row -> new CountByKey(row[0] == null ? nullLabel : row[0].toString(),
                        ((Number) row[1]).longValue()))
                .toList();
    }
}
