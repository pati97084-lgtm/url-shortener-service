package io.github.pati97084.shortener.common;

/** A link that existed but no longer redirects (disabled, expired or out of clicks). Mapped to HTTP 410. */
public class GoneException extends RuntimeException {

    public GoneException(String message) {
        super(message);
    }
}
