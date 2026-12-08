package io.github.pati97084.shortener.ratelimit;

import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * One token bucket per API client, kept in memory. Limits are per instance; a
 * multi-instance deployment would move the buckets to a shared store such as Redis.
 */
@Component
public class RateLimiter {

    private final Map<Long, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final Clock clock;

    public RateLimiter(Clock clock) {
        this.clock = clock;
    }

    public TokenBucket.Decision tryAcquire(Long clientId, int limitPerMinute) {
        TokenBucket bucket = buckets.compute(clientId, (id, existing) ->
                existing == null || existing.capacity() != limitPerMinute
                        ? new TokenBucket(limitPerMinute, clock)
                        : existing);
        return bucket.tryConsume();
    }
}
