package io.github.pati97084.shortener.click;

import io.github.pati97084.shortener.common.BusinessRuleException;
import io.github.pati97084.shortener.link.LinkService;
import io.github.pati97084.shortener.link.ShortLink;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Raw click data for clients who want to do their own analysis. The export is built in
 * memory, so it is capped at {@value #MAX_ROWS} rows and one year per request.
 */
@Service
@Transactional(readOnly = true)
public class ClickExportService {

    static final int MAX_ROWS = 100_000;
    static final int DEFAULT_DAYS = 30;
    static final int MAX_DAYS = 366;
    static final String[] HEADER = {"occurred_at", "referrer_host", "browser", "device", "country"};

    private final LinkService linkService;
    private final ClickEventRepository clicks;
    private final Clock clock;

    public ClickExportService(LinkService linkService, ClickEventRepository clicks, Clock clock) {
        this.linkService = linkService;
        this.clicks = clicks;
        this.clock = clock;
    }

    public ClickExport export(Long clientId, String code, LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_DAYS - 1L);
        if (end.isBefore(start)) {
            throw new BusinessRuleException("'to' must not be before 'from'");
        }
        if (ChronoUnit.DAYS.between(start, end) >= MAX_DAYS) {
            throw new BusinessRuleException("An export can cover at most " + MAX_DAYS + " days");
        }

        ShortLink link = linkService.requireOwnedLink(clientId, code);
        StringBuilder csv = new StringBuilder(CsvWriter.row(HEADER));
        for (Object[] row : clicks.exportRows(link.getId(), start, end, PageRequest.of(0, MAX_ROWS))) {
            csv.append(CsvWriter.row(
                    row[0].toString(),
                    row[1] == null ? null : row[1].toString(),
                    row[2].toString(),
                    row[3].toString(),
                    row[4] == null ? null : row[4].toString()));
        }
        String filename = link.getCode() + "-clicks-" + start + "-to-" + end + ".csv";
        return new ClickExport(filename, csv.toString());
    }
}
