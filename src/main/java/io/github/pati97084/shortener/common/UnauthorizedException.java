package io.github.pati97084.shortener.common;

/** Missing or invalid credentials. Mapped to HTTP 401. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
