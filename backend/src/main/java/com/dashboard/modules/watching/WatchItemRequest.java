package com.dashboard.modules.watching;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Map;

public record WatchItemRequest(
        @NotBlank @Size(max = 300) String title,
        @NotBlank @Size(max = 8) String mediaType,
        @NotBlank @Size(max = 16) String status,
        Integer tmdbId,
        @Size(max = 200) String posterPath,
        Integer releaseYear,
        String overview,
        @Min(1) @Max(10) Integer rating,
        // Not bean-validated: Double isn't supported by @Max, and this comes
        // from our own TMDB lookup rather than user input.
        Double tmdbRating,
        @PositiveOrZero Integer season,
        @PositiveOrZero Integer episode,
        @PositiveOrZero Integer totalSeasons,
        Map<Integer, Integer> seasonEpisodeCounts,
        Boolean seriesEnded,
        LocalDate startedAt,
        LocalDate endedAt,
        String notes) {
}
