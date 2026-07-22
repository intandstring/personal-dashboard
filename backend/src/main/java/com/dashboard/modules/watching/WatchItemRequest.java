package com.dashboard.modules.watching;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record WatchItemRequest(
        @NotBlank @Size(max = 300) String title,
        @NotBlank @Size(max = 8) String mediaType,
        @NotBlank @Size(max = 16) String status,
        Integer tmdbId,
        @Size(max = 200) String posterPath,
        Integer releaseYear,
        String overview,
        @Min(1) @Max(10) Integer rating,
        @PositiveOrZero Integer season,
        @PositiveOrZero Integer episode,
        @PositiveOrZero Integer totalSeasons,
        LocalDate startedAt,
        LocalDate endedAt,
        String notes) {
}
