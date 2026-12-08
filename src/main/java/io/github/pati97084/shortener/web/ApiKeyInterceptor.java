package io.github.pati97084.shortener.web;

import io.github.pati97084.shortener.client.ApiClient;
import io.github.pati97084.shortener.client.ApiClientService;
import io.github.pati97084.shortener.client.AuthenticatedClient;
import io.github.pati97084.shortener.common.RateLimitExceededException;
import io.github.pati97084.shortener.common.UnauthorizedException;
import io.github.pati97084.shortener.ratelimit.RateLimiter;
import io.github.pati97084.shortener.ratelimit.TokenBucket;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Authenticates {@code /api/**} requests by API key and applies the client's rate limit.
 * Rate limit headers are added to every authenticated response.
 */
@Component
public class ApiKeyInterceptor implements HandlerInterceptor {

    public static final String HEADER = "X-API-Key";
    public static final String CLIENT_ATTRIBUTE = "shortener.authenticatedClient";

    private final ApiClientService clientService;
    private final RateLimiter rateLimiter;

    public ApiKeyInterceptor(ApiClientService clientService, RateLimiter rateLimiter) {
        this.clientService = clientService;
        this.rateLimiter = rateLimiter;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String apiKey = request.getHeader(HEADER);
        if (apiKey == null || apiKey.isBlank()) {
            throw new UnauthorizedException("Missing " + HEADER + " header");
        }
        ApiClient client = clientService.authenticate(apiKey)
                .orElseThrow(() -> new UnauthorizedException("Invalid or revoked API key"));

        TokenBucket.Decision decision = rateLimiter.tryAcquire(client.getId(), client.getRateLimitPerMinute());
        response.setHeader("X-RateLimit-Limit", String.valueOf(client.getRateLimitPerMinute()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(decision.remaining()));
        if (!decision.allowed()) {
            throw new RateLimitExceededException(decision.retryAfterSeconds());
        }

        request.setAttribute(CLIENT_ATTRIBUTE, new AuthenticatedClient(client.getId(), client.getName()));
        return true;
    }
}
