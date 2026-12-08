package io.github.pati97084.shortener.common;

/** The client used up its request allowance. Mapped to HTTP 429 with a Retry-After header. */
public class RateLimitExceededException extends RuntimeException {

    private final long retryAfterSeconds;

    public RateLimitExceededException(long retryAfterSeconds) {
        super("Rate limit exceeded, retry in " + retryAfterSeconds + " second(s)");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
