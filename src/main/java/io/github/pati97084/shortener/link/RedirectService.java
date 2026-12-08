package io.github.pati97084.shortener.link;

import io.github.pati97084.shortener.click.ClickEvent;
import io.github.pati97084.shortener.click.ClickEventRepository;
import io.github.pati97084.shortener.click.ClickMetadata;
import io.github.pati97084.shortener.common.GoneException;
import io.github.pati97084.shortener.common.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RedirectService {

    private final ShortLinkRepository links;
    private final ClickEventRepository clicks;
    private final Clock clock;

    public RedirectService(ShortLinkRepository links, ClickEventRepository clicks, Clock clock) {
        this.links = links;
        this.clicks = clicks;
        this.clock = clock;
    }

    /**
     * Resolves a code to its destination and records the click.
     *
     * @throws NotFoundException if the code was never issued (or was deleted)
     * @throws GoneException if the link exists but is disabled, expired or out of clicks
     */
    @Transactional
    public String resolve(String code, ClickMetadata metadata) {
        ShortLink link = links.findByCode(code).orElseThrow(() -> new NotFoundException("Short link", code));
        Instant now = clock.instant();

        LinkStatus status = link.statusAt(now);
        if (status != LinkStatus.ACTIVE) {
            throw new GoneException(goneMessage(status));
        }
        if (links.registerClick(link.getId(), now) == 0) {
            // A concurrent redirect used the last allowed click between our read and the update.
            throw new GoneException(goneMessage(LinkStatus.EXHAUSTED));
        }

        clicks.save(new ClickEvent(link, now, metadata.referrerHost(), metadata.browser(), metadata.device(),
                metadata.countryCode()));
        return link.getTargetUrl();
    }

    private static String goneMessage(LinkStatus status) {
        return switch (status) {
            case DISABLED -> "This link has been disabled";
            case EXPIRED -> "This link has expired";
            case EXHAUSTED -> "This link has reached its click limit";
            case ACTIVE -> throw new IllegalArgumentException("Active links are not gone");
        };
    }
}
