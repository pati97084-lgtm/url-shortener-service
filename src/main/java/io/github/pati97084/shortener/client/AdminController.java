package io.github.pati97084.shortener.client;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Manages API clients. Every request needs the {@code X-Admin-Token} header.
 */
@RestController
@RequestMapping("/admin/clients")
@Tag(name = "Admin", description = "API client management (requires X-Admin-Token)")
public class AdminController {

    private final ApiClientService clientService;

    public AdminController(ApiClientService clientService) {
        this.clientService = clientService;
    }

    @PostMapping
    @Operation(summary = "Create an API client; the response contains its key, shown only once")
    public ResponseEntity<CreatedApiClient> create(@Valid @RequestBody CreateApiClientRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clientService.create(request));
    }

    @GetMapping
    @Operation(summary = "List API clients")
    public List<ApiClientResponse> list() {
        return clientService.list();
    }

    @PostMapping("/{clientId}/revoke")
    @Operation(summary = "Revoke an API client's key")
    public ApiClientResponse revoke(@PathVariable Long clientId) {
        return clientService.revoke(clientId);
    }
}
