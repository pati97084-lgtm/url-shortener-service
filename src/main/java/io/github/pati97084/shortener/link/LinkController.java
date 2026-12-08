package io.github.pati97084.shortener.link;

import io.github.pati97084.shortener.click.ClickExport;
import io.github.pati97084.shortener.click.ClickExportService;
import io.github.pati97084.shortener.click.LinkStatsResponse;
import io.github.pati97084.shortener.click.LinkStatsService;
import io.github.pati97084.shortener.client.AuthenticatedClient;
import io.github.pati97084.shortener.common.PageResponse;
import io.github.pati97084.shortener.web.ApiKeyInterceptor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/links")
@Tag(name = "Links", description = "Create and manage short links (requires X-API-Key)")
public class LinkController {

    private static final MediaType TEXT_CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final LinkService linkService;
    private final LinkStatsService statsService;
    private final ClickExportService exportService;

    public LinkController(LinkService linkService, LinkStatsService statsService,
                          ClickExportService exportService) {
        this.linkService = linkService;
        this.statsService = statsService;
        this.exportService = exportService;
    }

    @PostMapping
    @Operation(summary = "Shorten a URL")
    public ResponseEntity<LinkResponse> create(
            @Parameter(hidden = true) @RequestAttribute(ApiKeyInterceptor.CLIENT_ATTRIBUTE) AuthenticatedClient client,
            @Valid @RequestBody CreateLinkRequest request) {
        LinkResponse link = linkService.create(client.id(), request);
        return ResponseEntity.created(URI.create("/api/links/" + link.code())).body(link);
    }

    @PostMapping("/bulk")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Shorten up to 100 URLs; failures are reported per item")
    public BulkCreateResponse createAll(
            @Parameter(hidden = true) @RequestAttribute(ApiKeyInterceptor.CLIENT_ATTRIBUTE) AuthenticatedClient client,
            @Valid @RequestBody BulkCreateRequest request) {
        return linkService.createAll(client.id(), request);
    }

    @GetMapping
    @Operation(summary = "List your links, newest first, optionally filtered by text or tag")
    public PageResponse<LinkResponse> list(
            @Parameter(hidden = true) @RequestAttribute(ApiKeyInterceptor.CLIENT_ATTRIBUTE) AuthenticatedClient client,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return linkService.list(client.id(), q, tag, page, size);
    }

    @GetMapping("/{code}")
    @Operation(summary = "Get one of your links")
    public LinkResponse get(
            @Parameter(hidden = true) @RequestAttribute(ApiKeyInterceptor.CLIENT_ATTRIBUTE) AuthenticatedClient client,
            @PathVariable String code) {
        return linkService.get(client.id(), code);
    }

    @PatchMapping("/{code}")
    @Operation(summary = "Change a link's destination, title, expiry, click limit, tags or active flag")
    public LinkResponse update(
            @Parameter(hidden = true) @RequestAttribute(ApiKeyInterceptor.CLIENT_ATTRIBUTE) AuthenticatedClient client,
            @PathVariable String code,
            @Valid @RequestBody UpdateLinkRequest request) {
        return linkService.update(client.id(), code, request);
    }

    @DeleteMapping("/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a link and its click history")
    public void delete(
            @Parameter(hidden = true) @RequestAttribute(ApiKeyInterceptor.CLIENT_ATTRIBUTE) AuthenticatedClient client,
            @PathVariable String code) {
        linkService.delete(client.id(), code);
    }

    @GetMapping("/{code}/stats")
    @Operation(summary = "Click statistics for the last N days (UTC)")
    public LinkStatsResponse stats(
            @Parameter(hidden = true) @RequestAttribute(ApiKeyInterceptor.CLIENT_ATTRIBUTE) AuthenticatedClient client,
            @PathVariable String code,
            @RequestParam(defaultValue = "30") int days) {
        return statsService.stats(client.id(), code, days);
    }

    @GetMapping("/{code}/clicks.csv")
    @Operation(summary = "Download individual clicks as CSV (defaults to the last 30 days, UTC)")
    public ResponseEntity<String> exportClicks(
            @Parameter(hidden = true) @RequestAttribute(ApiKeyInterceptor.CLIENT_ATTRIBUTE) AuthenticatedClient client,
            @PathVariable String code,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        ClickExport export = exportService.export(client.id(), code, from, to);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(export.filename()).build().toString())
                .contentType(TEXT_CSV)
                .body(export.content());
    }
}
