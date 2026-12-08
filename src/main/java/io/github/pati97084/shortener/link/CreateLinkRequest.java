package io.github.pati97084.shortener.link;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/**
 * @param url destination, http or https
 * @param alias optional custom code; a random one is generated when absent
 * @param expiresAt optional time after which the link stops redirecting
 * @param maxClicks optional number of redirects after which the link stops working
 * @param utm optional campaign parameters appended to {@code url}
 * @param tags optional labels for organising links, e.g. a campaign or channel name
 */
public record CreateLinkRequest(
        @NotBlank @Size(max = 2048) String url,
        @Size(max = 32) String alias,
        @Size(max = 200) String title,
        Instant expiresAt,
        @Positive Long maxClicks,
        @Valid UtmParameters utm,
        List<String> tags) {
}
