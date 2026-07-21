package com.dashboard.core.layout;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PaneRequest(@NotBlank @Size(max = 64) String name) {
}
