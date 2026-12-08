package io.github.pati97084.shortener.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param baseUrl public address short links are served from, e.g. {@code https://sho.rt}
 * @param adminToken shared secret for the {@code /admin} endpoints that manage API clients
 * @param codeLength length of generated codes; 7 base-62 characters give about 3.5 trillion codes
 * @param defaultRateLimitPerMinute API requests per minute for new clients
 * @param blockedHosts destination hosts that may not be shortened (subdomains included)
 * @param reservedCodes codes that would clash with application paths
 * @param clickRetentionDays individual click records older than this are deleted nightly
 */
@ConfigurationProperties(prefix = "shortener")
public record ShortenerProperties(
        @DefaultValue("http://localhost:8080") String baseUrl,
        String adminToken,
        @DefaultValue("7") int codeLength,
        @DefaultValue("60") int defaultRateLimitPerMinute,
        @DefaultValue({"localhost", "127.0.0.1"}) List<String> blockedHosts,
        @DefaultValue({"api", "admin", "actuator", "swagger-ui", "v3", "error", "health", "login"})
        List<String> reservedCodes,
        @DefaultValue("395") int clickRetentionDays) {

    public ShortenerProperties {
        if (clickRetentionDays < 1) {
            throw new IllegalArgumentException("shortener.click-retention-days must be at least 1");
        }
    }

    public String shortUrl(String code) {
        return baseUrl.replaceAll("/+$", "") + "/" + code;
    }
}
