package com.dashboard.modules.fitness;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

public record WorkoutRequest(
        @NotNull LocalDate date,
        @NotBlank @Size(max = 32) String type,
        @Min(1) int durationMinutes,
        LocalTime startTime,
        @Positive Double amount,
        String notes) {
}
