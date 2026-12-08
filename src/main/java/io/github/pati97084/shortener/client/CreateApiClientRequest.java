package io.github.pati97084.shortener.client;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param rateLimitPerMinute optional; defaults to {@code shortener.default-rate-limit-per-minute}
 */
public record CreateApiClientRequest(
        @NotBlank @Size(max = 80) String name,
        @Min(1) @Max(10_000) Integer rateLimitPerMinute) {
}
