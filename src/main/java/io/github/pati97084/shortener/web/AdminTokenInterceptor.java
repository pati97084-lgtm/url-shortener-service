package io.github.pati97084.shortener.web;

import io.github.pati97084.shortener.common.UnauthorizedException;
import io.github.pati97084.shortener.config.ShortenerProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Protects {@code /admin/**} with a shared token. If no token is configured the admin
 * endpoints are disabled entirely. The comparison is constant-time.
 */
@Component
public class AdminTokenInterceptor implements HandlerInterceptor {

    public static final String HEADER = "X-Admin-Token";

    private final byte[] expectedToken;

    public AdminTokenInterceptor(ShortenerProperties properties) {
        String token = properties.adminToken();
        this.expectedToken = token == null || token.isBlank() ? null : token.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String provided = request.getHeader(HEADER);
        boolean valid = expectedToken != null
                && provided != null
                && MessageDigest.isEqual(expectedToken, provided.getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            throw new UnauthorizedException("Missing or invalid " + HEADER + " header");
        }
        return true;
    }
}
