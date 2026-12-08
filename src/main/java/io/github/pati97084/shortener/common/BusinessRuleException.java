package io.github.pati97084.shortener.common;

/** A well-formed request that is not allowed. Mapped to HTTP 422. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
