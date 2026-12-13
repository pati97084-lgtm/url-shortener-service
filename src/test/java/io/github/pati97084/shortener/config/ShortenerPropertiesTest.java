package io.github.pati97084.shortener.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ShortenerPropertiesTest {

    @ParameterizedTest
    @ValueSource(strings = {"https://sho.rt", "https://sho.rt/", "https://sho.rt//"})
    void shortUrlsNeverContainADoubleSlash(String baseUrl) {
        ShortenerProperties properties = new ShortenerProperties(baseUrl, "token", 7, 60, List.of(), List.of(), 395);

        assertThat(properties.shortUrl("abc1234")).isEqualTo("https://sho.rt/abc1234");
    }
}
