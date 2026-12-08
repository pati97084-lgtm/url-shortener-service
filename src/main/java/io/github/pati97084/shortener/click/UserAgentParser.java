package io.github.pati97084.shortener.click;

import java.util.List;
import java.util.Locale;

/**
 * Lightweight user-agent classification for click analytics. It only needs to be
 * good enough for aggregate charts, so it relies on well-known tokens rather than a
 * full user-agent database. Order matters: Edge and Opera also contain "Chrome",
 * and Chrome contains "Safari".
 */
public final class UserAgentParser {

    public record UserAgentInfo(Browser browser, DeviceType device) {
    }

    private static final List<String> BOT_TOKENS = List.of(
            "bot", "crawl", "spider", "slurp", "facebookexternalhit", "whatsapp", "preview",
            "curl/", "wget/", "python-requests", "okhttp", "go-http-client", "java/", "httpclient");

    private UserAgentParser() {
    }

    public static UserAgentInfo parse(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return new UserAgentInfo(Browser.OTHER, DeviceType.BOT);
        }
        String ua = userAgent.toLowerCase(Locale.ROOT);
        return new UserAgentInfo(browserOf(ua), deviceOf(ua));
    }

    private static Browser browserOf(String ua) {
        if (ua.contains("edg/") || ua.contains("edga/") || ua.contains("edgios/")) {
            return Browser.EDGE;
        }
        if (ua.contains("opr/") || ua.contains("opera")) {
            return Browser.OPERA;
        }
        if (ua.contains("firefox/") || ua.contains("fxios/")) {
            return Browser.FIREFOX;
        }
        if (ua.contains("chrome/") || ua.contains("crios/")) {
            return Browser.CHROME;
        }
        if (ua.contains("safari/")) {
            return Browser.SAFARI;
        }
        return Browser.OTHER;
    }

    private static DeviceType deviceOf(String ua) {
        if (BOT_TOKENS.stream().anyMatch(ua::contains)) {
            return DeviceType.BOT;
        }
        if (ua.contains("ipad") || ua.contains("tablet") || (ua.contains("android") && !ua.contains("mobile"))) {
            return DeviceType.TABLET;
        }
        if (ua.contains("mobi") || ua.contains("iphone") || ua.contains("android")) {
            return DeviceType.MOBILE;
        }
        return DeviceType.DESKTOP;
    }
}
