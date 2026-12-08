package io.github.pati97084.shortener.client;

import java.time.Instant;

/**
 * Returned once when a client is created. {@code apiKey} cannot be retrieved again.
 */
public record CreatedApiClient(
        Long id,
        String name,
        String apiKey,
        String keyPrefix,
        int rateLimitPerMinute,
        Instant createdAt) {
}
