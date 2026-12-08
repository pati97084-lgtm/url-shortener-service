package io.github.pati97084.shortener.link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.pati97084.shortener.common.BusinessRuleException;
import io.github.pati97084.shortener.config.ShortenerProperties;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class UrlValidatorTest {

    private final UrlValidator validator = new UrlValidator(new ShortenerProperties(
            "https://sho.rt", "token", 7, 60, List.of("localhost", "internal.example"), List.of("api"), 395));

    @Test
    void acceptsHttpAndHttpsUrls() {
        assertThat(validator.validate(" https://example.com/docs?page=2#intro "))
                .isEqualTo("https://example.com/docs?page=2#intro");
        assertThat(validator.validate("HTTP://Example.com")).isEqualTo("HTTP://Example.com");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ftp://example.com/file", "javascript:alert(1)", "mailto:a@example.com", "example.com"})
    void rejectsOtherSchemes(String url) {
        assertThatThrownBy(() -> validator.validate(url))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Only http and https URLs can be shortened");
    }

    @Test
    void rejectsMalformedUrls() {
        assertThatThrownBy(() -> validator.validate("https://exa mple.com"))
                .hasMessage("url is not a valid URL");
        assertThatThrownBy(() -> validator.validate("https:///path-only"))
                .hasMessage("url must include a host name");
    }

    @Test
    void rejectsLinksBackToTheShortener() {
        assertThatThrownBy(() -> validator.validate("https://SHO.RT/abc123"))
                .hasMessageContaining("cannot be shortened again");
    }

    @Test
    void rejectsBlockedHostsAndTheirSubdomains() {
        assertThatThrownBy(() -> validator.validate("http://localhost:8080/admin"))
                .hasMessage("Links to localhost are not allowed");
        assertThatThrownBy(() -> validator.validate("https://wiki.internal.example/page"))
                .hasMessage("Links to wiki.internal.example are not allowed");
        assertThat(validator.validate("https://notinternal.example/page")).isNotNull();
    }

    @Test
    void rejectsOverlongUrls() {
        String longUrl = "https://example.com/" + "a".repeat(UrlValidator.MAX_LENGTH);

        assertThatThrownBy(() -> validator.validate(longUrl)).hasMessageContaining("at most 2048");
    }
}
