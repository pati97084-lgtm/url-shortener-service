package io.github.pati97084.shortener.link;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Partial update; {@code null} fields are left unchanged. Because {@code null} means
 * "no change", removing an expiry or click limit uses the explicit flags.
 */
public record UpdateLinkRequest(
        @Size(max = 2048) String url,
        @Size(max = 200) String title,
        Instant expiresAt,
        Boolean removeExpiry,
        @Positive Long maxClicks,
        Boolean removeClickLimit,
        Boolean active) {
}
