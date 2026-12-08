package io.github.pati97084.shortener.link;

public enum LinkStatus {
    /** Redirects normally. */
    ACTIVE,
    /** Switched off by its owner. */
    DISABLED,
    /** Past its expiry time. */
    EXPIRED,
    /** Reached its maximum number of clicks. */
    EXHAUSTED
}
