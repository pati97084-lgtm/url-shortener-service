package io.github.pati97084.shortener.link;

import jakarta.validation.constraints.Size;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Google Analytics campaign parameters to append to a destination URL. Blank values
 * are ignored.
 */
public record UtmParameters(
        @Size(max = 100) String source,
        @Size(max = 100) String medium,
        @Size(max = 100) String campaign,
        @Size(max = 100) String term,
        @Size(max = 100) String content) {

    public boolean isEmpty() {
        return asQueryParameters().isEmpty();
    }

    /** Non-blank values keyed by their {@code utm_*} parameter name, in the conventional order. */
    public Map<String, String> asQueryParameters() {
        Map<String, String> parameters = new LinkedHashMap<>();
        put(parameters, "utm_source", source);
        put(parameters, "utm_medium", medium);
        put(parameters, "utm_campaign", campaign);
        put(parameters, "utm_term", term);
        put(parameters, "utm_content", content);
        return parameters;
    }

    private static void put(Map<String, String> parameters, String name, String value) {
        if (value != null && !value.isBlank()) {
            parameters.put(name, value.strip());
        }
    }
}
