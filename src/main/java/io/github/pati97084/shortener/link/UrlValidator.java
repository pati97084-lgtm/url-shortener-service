package io.github.pati97084.shortener.link;

import io.github.pati97084.shortener.common.BusinessRuleException;
import io.github.pati97084.shortener.config.ShortenerProperties;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Checks destination URLs before they are shortened: only absolute http(s) URLs with a
 * host are accepted, and links back to the shortener itself or to blocked hosts are
 * refused so the service cannot be used to build redirect loops or mask internal hosts.
 */
@Component
public class UrlValidator {

    static final int MAX_LENGTH = 2048;

    private final String ownHost;
    private final Set<String> blockedHosts;

    public UrlValidator(ShortenerProperties properties) {
        this.ownHost = hostOf(properties.baseUrl());
        this.blockedHosts = properties.blockedHosts().stream()
                .map(host -> host.strip().toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    public String validate(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new BusinessRuleException("url is required");
        }
        String url = rawUrl.strip();
        if (url.length() > MAX_LENGTH) {
            throw new BusinessRuleException("url must be at most " + MAX_LENGTH + " characters");
        }

        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw new BusinessRuleException("url is not a valid URL");
        }
        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            throw new BusinessRuleException("Only http and https URLs can be shortened");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new BusinessRuleException("url must include a host name");
        }

        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if (normalizedHost.equals(ownHost)) {
            throw new BusinessRuleException("Links to this shortener cannot be shortened again");
        }
        if (isBlocked(normalizedHost)) {
            throw new BusinessRuleException("Links to " + normalizedHost + " are not allowed");
        }
        return url;
    }

    private boolean isBlocked(String host) {
        return blockedHosts.stream().anyMatch(blocked -> host.equals(blocked) || host.endsWith("." + blocked));
    }

    private static String hostOf(String url) {
        String host = URI.create(url).getHost();
        return host == null ? "" : host.toLowerCase(Locale.ROOT);
    }
}
