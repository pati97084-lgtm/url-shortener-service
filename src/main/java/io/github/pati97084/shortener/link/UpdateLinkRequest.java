package io.github.pati97084.shortener.link;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/**
 * Partial update; {@code null} fields are left unchanged. Because {@code null} means
 * "no change", removing an expiry or click limit uses the explicit flags. {@code tags}
 * replaces the whole set; send an empty list to remove all tags.
 */
public record UpdateLinkRequest(
        @Size(max = 2048) String url,
        @Size(max = 200) String title,
        Instant expiresAt,
        Boolean removeExpiry,
        @Positive Long maxClicks,
        Boolean removeClickLimit,
        Boolean active,
        List<String> tags) {
}
