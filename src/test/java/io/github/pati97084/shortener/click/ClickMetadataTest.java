package io.github.pati97084.shortener.click;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ClickMetadataTest {

    @Test
    void extractsReferrerHostWithoutWww() {
        assertThat(ClickMetadata.referrerHost("https://www.google.com/search?q=shortener")).isEqualTo("google.com");
        assertThat(ClickMetadata.referrerHost("https://News.YCombinator.com/item?id=1"))
                .isEqualTo("news.ycombinator.com");
    }

    @Test
    void ignoresMissingOrUnparseableReferrers() {
        assertThat(ClickMetadata.referrerHost(null)).isNull();
        assertThat(ClickMetadata.referrerHost("  ")).isNull();
        assertThat(ClickMetadata.referrerHost("not a url")).isNull();
        assertThat(ClickMetadata.referrerHost("android-app://com.slack")).isEqualTo("com.slack");
    }

    @Test
    void acceptsOnlyTwoLetterCountryCodes() {
        assertThat(ClickMetadata.countryCode("de")).isEqualTo("DE");
        assertThat(ClickMetadata.countryCode(" US ")).isEqualTo("US");
        assertThat(ClickMetadata.countryCode("XX")).isNull();
        assertThat(ClickMetadata.countryCode("T1")).isNull();
        assertThat(ClickMetadata.countryCode("USA")).isNull();
        assertThat(ClickMetadata.countryCode(null)).isNull();
    }

    @Test
    void combinesHeadersIntoMetadata() {
        ClickMetadata metadata = ClickMetadata.from(
                "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 "
                        + "(KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1",
                "https://t.co/abc",
                "gb");

        assertThat(metadata).isEqualTo(new ClickMetadata("t.co", Browser.SAFARI, DeviceType.MOBILE, "GB"));
    }
}
