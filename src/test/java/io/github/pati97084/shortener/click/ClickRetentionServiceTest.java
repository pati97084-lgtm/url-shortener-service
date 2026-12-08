package io.github.pati97084.shortener.click;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import io.github.pati97084.shortener.config.ShortenerProperties;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ClickRetentionServiceTest {

    @Mock
    private ClickEventRepository clicks;

    @Test
    void deletesClicksOlderThanTheRetentionWindow() {
        ShortenerProperties properties = properties(30);
        Clock clock = Clock.fixed(Instant.parse("2027-03-31T12:00:00Z"), ZoneOffset.UTC);
        when(clicks.deleteOlderThan(LocalDate.parse("2027-03-01"))).thenReturn(42);

        int deleted = new ClickRetentionService(clicks, properties, clock).purge();

        assertThat(deleted).isEqualTo(42);
    }

    @Test
    void retentionMustBePositive() {
        assertThatThrownBy(() -> properties(0)).isInstanceOf(IllegalArgumentException.class);
    }

    private static ShortenerProperties properties(int retentionDays) {
        return new ShortenerProperties("https://sho.rt", "token", 7, 60, List.of(), List.of(), retentionDays);
    }
}
