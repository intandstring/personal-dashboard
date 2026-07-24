package com.dashboard.modules.planner;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

public record PlannerEventRequest(
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 32) String category,
        @NotNull LocalDate date,
        LocalDate endDate,
        LocalTime startTime,
        LocalTime endTime,
        @Size(max = 500) String notes) {
}
