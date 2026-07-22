package com.dashboard.modules.links;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record LinkRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 2048) String url,
        @Size(max = 300) String description,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags) {
}
