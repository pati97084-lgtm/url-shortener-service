package io.github.pati97084.shortener.click;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The coarse facts kept about a click, derived from request headers.
 */
public record ClickMetadata(String referrerHost, Browser browser, DeviceType device, String countryCode) {

    private static final Pattern COUNTRY = Pattern.compile("[A-Z]{2}");
    private static final int MAX_HOST_LENGTH = 255;

    public static ClickMetadata from(String userAgent, String referer, String countryHeader) {
        UserAgentParser.UserAgentInfo agent = UserAgentParser.parse(userAgent);
        return new ClickMetadata(referrerHost(referer), agent.browser(), agent.device(), countryCode(countryHeader));
    }

    /** Host of the referring page without a leading {@code www.}, or null when unknown. */
    static String referrerHost(String referer) {
        if (referer == null || referer.isBlank()) {
            return null;
        }
        try {
            String host = new URI(referer.strip()).getHost();
            if (host == null) {
                return null;
            }
            host = host.toLowerCase(Locale.ROOT);
            if (host.startsWith("www.")) {
                host = host.substring(4);
            }
            return host.length() > MAX_HOST_LENGTH ? host.substring(0, MAX_HOST_LENGTH) : host;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    /** ISO 3166 alpha-2 code, or null for missing, malformed or unknown ("XX") values. */
    static String countryCode(String header) {
        if (header == null) {
            return null;
        }
        String code = header.strip().toUpperCase(Locale.ROOT);
        return COUNTRY.matcher(code).matches() && !code.equals("XX") ? code : null;
    }
}
