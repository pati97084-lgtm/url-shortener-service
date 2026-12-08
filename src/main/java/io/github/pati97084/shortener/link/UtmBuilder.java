package io.github.pati97084.shortener.link;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Appends UTM parameters to a URL. Existing query parameters and the fragment are kept;
 * an existing {@code utm_*} parameter is replaced when a new value for it is given.
 */
public final class UtmBuilder {

    private UtmBuilder() {
    }

    public static String apply(String url, UtmParameters utm) {
        if (utm == null || utm.isEmpty()) {
            return url;
        }
        Map<String, String> additions = utm.asQueryParameters();

        int hash = url.indexOf('#');
        String fragment = hash >= 0 ? url.substring(hash) : "";
        String withoutFragment = hash >= 0 ? url.substring(0, hash) : url;

        int question = withoutFragment.indexOf('?');
        String base = question >= 0 ? withoutFragment.substring(0, question) : withoutFragment;
        String query = question >= 0 ? withoutFragment.substring(question + 1) : "";

        List<String> parameters = new ArrayList<>();
        for (String parameter : query.split("&")) {
            if (!parameter.isEmpty() && !additions.containsKey(nameOf(parameter))) {
                parameters.add(parameter);
            }
        }
        additions.forEach((name, value) -> parameters.add(name + "=" + URLEncoder.encode(value, StandardCharsets.UTF_8)));

        return base + "?" + String.join("&", parameters) + fragment;
    }

    private static String nameOf(String parameter) {
        int equals = parameter.indexOf('=');
        return equals >= 0 ? parameter.substring(0, equals) : parameter;
    }
}
