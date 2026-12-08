package io.github.pati97084.shortener.ratelimit;

import java.time.Clock;

/**
 * Classic token bucket: holds up to {@code capacity} tokens, refilled continuously at
 * {@code capacity} tokens per minute. Each request takes one token, which allows short
 * bursts while enforcing the average rate.
 */
public final class TokenBucket {

    /**
     * @param remaining whole tokens left after this request
     * @param retryAfterSeconds when rejected, how long until a token is available (at least 1)
     */
    public record Decision(boolean allowed, long remaining, long retryAfterSeconds) {
    }

    private final int capacity;
    private final double refillPerMilli;
    private final Clock clock;
    private double tokens;
    private long lastRefillMillis;

    public TokenBucket(int capacityPerMinute, Clock clock) {
        if (capacityPerMinute < 1) {
            throw new IllegalArgumentException("capacityPerMinute must be at least 1");
        }
        this.capacity = capacityPerMinute;
        this.refillPerMilli = capacityPerMinute / 60_000.0;
        this.clock = clock;
        this.tokens = capacityPerMinute;
        this.lastRefillMillis = clock.millis();
    }

    public synchronized Decision tryConsume() {
        refill();
        if (tokens >= 1.0) {
            tokens -= 1.0;
            return new Decision(true, (long) Math.floor(tokens), 0);
        }
        long waitMillis = (long) Math.ceil((1.0 - tokens) / refillPerMilli);
        long retryAfterSeconds = Math.max(1, (waitMillis + 999) / 1000);
        return new Decision(false, 0, retryAfterSeconds);
    }

    public int capacity() {
        return capacity;
    }

    private void refill() {
        long now = clock.millis();
        long elapsed = now - lastRefillMillis;
        if (elapsed > 0) {
            tokens = Math.min(capacity, tokens + elapsed * refillPerMilli);
            lastRefillMillis = now;
        }
    }
}
