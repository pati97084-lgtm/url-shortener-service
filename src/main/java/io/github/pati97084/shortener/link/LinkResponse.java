package io.github.pati97084.shortener.link;

import java.time.Instant;
import java.util.List;

public record LinkResponse(
        String code,
        String shortUrl,
        String targetUrl,
        String title,
        List<String> tags,
        LinkStatus status,
        boolean active,
        Instant expiresAt,
        Long maxClicks,
        long clickCount,
        Instant createdAt,
        Instant updatedAt,
        Instant lastClickedAt) {
}
