package io.github.pati97084.shortener.client;

/**
 * The API client a request was authenticated as. Stored as a request attribute by the
 * API key interceptor and injected into controllers.
 */
public record AuthenticatedClient(Long id, String name) {
}
