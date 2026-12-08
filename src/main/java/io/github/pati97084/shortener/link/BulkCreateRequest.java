package io.github.pati97084.shortener.link;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record BulkCreateRequest(
        @NotEmpty @Size(max = 100) List<@Valid CreateLinkRequest> links) {
}
