package com.dashboard.modules.journal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Markdown source as typed; the client renders it. */
public record JournalEntryRequest(
        @NotBlank @Size(max = 10_000) String body) {
}
