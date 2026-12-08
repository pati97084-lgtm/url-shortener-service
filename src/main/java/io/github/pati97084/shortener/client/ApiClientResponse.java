package io.github.pati97084.shortener.client;

import java.time.Instant;

public record ApiClientResponse(
        Long id,
        String name,
        String keyPrefix,
        boolean active,
        int rateLimitPerMinute,
        Instant createdAt,
        Instant revokedAt) {

    public static ApiClientResponse from(ApiClient client) {
        return new ApiClientResponse(client.getId(), client.getName(), client.getKeyPrefix(), client.isActive(),
                client.getRateLimitPerMinute(), client.getCreatedAt(), client.getRevokedAt());
    }
}
