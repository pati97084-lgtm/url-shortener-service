package io.github.pati97084.shortener.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TokenBucketTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2027-03-01T12:00:00Z"));

    @Test
    void allowsBurstUpToCapacityThenRejects() {
        TokenBucket bucket = new TokenBucket(3, clock);

        assertThat(bucket.tryConsume().remaining()).isEqualTo(2);
        assertThat(bucket.tryConsume().remaining()).isEqualTo(1);
        assertThat(bucket.tryConsume().allowed()).isTrue();

        TokenBucket.Decision rejected = bucket.tryConsume();
        assertThat(rejected.allowed()).isFalse();
        assertThat(rejected.remaining()).isZero();
        assertThat(rejected.retryAfterSeconds()).isEqualTo(20);
    }

    @Test
    void refillsGraduallyOverTime() {
        TokenBucket bucket = new TokenBucket(60, clock);
        for (int i = 0; i < 60; i++) {
            bucket.tryConsume();
        }
        assertThat(bucket.tryConsume().allowed()).isFalse();

        clock.advance(Duration.ofSeconds(1));

        assertThat(bucket.tryConsume().allowed()).isTrue();
        assertThat(bucket.tryConsume().allowed()).isFalse();
    }

    @Test
    void neverHoldsMoreThanCapacity() {
        TokenBucket bucket = new TokenBucket(5, clock);
        clock.advance(Duration.ofHours(1));

        assertThat(bucket.tryConsume().remaining()).isEqualTo(4);
    }

    @Test
    void retryAfterIsAtLeastOneSecond() {
        TokenBucket bucket = new TokenBucket(6000, clock);
        for (int i = 0; i < 6000; i++) {
            bucket.tryConsume();
        }

        assertThat(bucket.tryConsume().retryAfterSeconds()).isEqualTo(1);
    }

    @Test
    void rejectsZeroCapacity() {
        assertThatThrownBy(() -> new TokenBucket(0, clock)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void limiterKeepsOneBucketPerClientAndResetsWhenLimitChanges() {
        RateLimiter limiter = new RateLimiter(clock);

        assertThat(limiter.tryAcquire(1L, 1).allowed()).isTrue();
        assertThat(limiter.tryAcquire(1L, 1).allowed()).isFalse();
        assertThat(limiter.tryAcquire(2L, 1).allowed()).isTrue();
        assertThat(limiter.tryAcquire(1L, 5).allowed()).isTrue();
    }
}
