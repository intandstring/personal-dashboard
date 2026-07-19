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
        @Size(max = 64) String platform,
        @NotNull GameStatus status,
        @Min(1) @Max(10) Integer rating,
        @PositiveOrZero double hoursPlayed,
        LocalDate startedAt,
        LocalDate finishedAt,
        String notes) {
}
