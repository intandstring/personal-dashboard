package com.dashboard.modules.games;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record GameRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 32) String platform,
        @NotBlank @Size(max = 16) String status,
        @Min(1) @Max(10) Integer rating,
        @PositiveOrZero double hoursPlayed,
        LocalDate startedAt,
        LocalDate endedAt,
        String notes,
        Integer igdbId,
        @Size(max = 64) String igdbCoverId,
        LocalDate releasedAt,
        // Not bean-validated: Double isn't supported by @Max, and this comes
        // from our own IGDB lookup rather than user input.
        Double igdbRating,
        @Size(max = 200) String developer,
        @PositiveOrZero Integer hoursToBeat) {
}
