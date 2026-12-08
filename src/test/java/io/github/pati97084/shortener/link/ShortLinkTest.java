package io.github.pati97084.shortener.link;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.pati97084.shortener.client.ApiClient;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ShortLinkTest {

    private static final Instant NOW = Instant.parse("2027-03-01T12:00:00Z");

    private final ApiClient client = new ApiClient("Marketing", "hash", "sk_abcd", 60, NOW);

    @Test
    void newLinksAreActive() {
        ShortLink link = new ShortLink("abc1234", "https://example.com", null, client, null, null, NOW);

        assertThat(link.statusAt(NOW)).isEqualTo(LinkStatus.ACTIVE);
    }

    @Test
    void expiresExactlyAtExpiryTime() {
        Instant expiry = NOW.plus(Duration.ofDays(7));
        ShortLink link = new ShortLink("abc1234", "https://example.com", null, client, expiry, null, NOW);

        assertThat(link.statusAt(expiry.minusSeconds(1))).isEqualTo(LinkStatus.ACTIVE);
        assertThat(link.statusAt(expiry)).isEqualTo(LinkStatus.EXPIRED);
    }

    @Test
    void exhaustedWhenClickLimitReached() {
        ShortLink link = new ShortLink("abc1234", "https://example.com", null, client, null, 3L, NOW);
        ReflectionTestUtils.setField(link, "clickCount", 3L);

        assertThat(link.statusAt(NOW)).isEqualTo(LinkStatus.EXHAUSTED);
    }

    @Test
    void disabledTakesPrecedence() {
        ShortLink link = new ShortLink("abc1234", "https://example.com", null, client, NOW.minusSeconds(5), 1L, NOW);
        link.setActive(false, NOW);

        assertThat(link.statusAt(NOW)).isEqualTo(LinkStatus.DISABLED);
    }
}
