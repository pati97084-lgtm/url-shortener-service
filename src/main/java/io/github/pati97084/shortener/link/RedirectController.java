package io.github.pati97084.shortener.link;

import io.github.pati97084.shortener.click.ClickMetadata;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.net.URI;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * The public side of the service: {@code GET /{code}} answers with a 302 to the
 * destination. Responses are marked {@code no-store} so browsers and proxies come back
 * for every click, which keeps statistics and click limits accurate.
 */
@RestController
@Tag(name = "Redirect")
public class RedirectController {

    /** Country header set by Cloudflare; other CDNs can be mapped onto it at the proxy. */
    static final String COUNTRY_HEADER = "CF-IPCountry";

    private final RedirectService redirectService;

    public RedirectController(RedirectService redirectService) {
        this.redirectService = redirectService;
    }

    @GetMapping("/{code:[A-Za-z0-9_-]+}")
    @Operation(summary = "Follow a short link")
    public ResponseEntity<Void> redirect(
            @PathVariable String code,
            @RequestHeader(value = HttpHeaders.USER_AGENT, required = false) String userAgent,
            @RequestHeader(value = HttpHeaders.REFERER, required = false) String referer,
            @RequestHeader(value = COUNTRY_HEADER, required = false) String country) {
        String target = redirectService.resolve(code, ClickMetadata.from(userAgent, referer, country));
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(target))
                .cacheControl(CacheControl.noStore())
                .build();
    }
}
