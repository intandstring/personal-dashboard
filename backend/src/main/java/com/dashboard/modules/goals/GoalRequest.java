package com.dashboard.modules.goals;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record GoalRequest(
        @NotBlank @Size(max = 200) String title,
        String description,
        @Positive double targetValue,
        @PositiveOrZero double currentValue,
        @Size(max = 32) String unit,
        LocalDate deadline,
        @NotBlank @Size(max = 16) String status) {
}
