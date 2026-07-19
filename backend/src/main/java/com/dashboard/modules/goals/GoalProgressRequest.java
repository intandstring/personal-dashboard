package com.dashboard.modules.goals;

import jakarta.validation.constraints.PositiveOrZero;

public record GoalProgressRequest(
        @PositiveOrZero double value,
        String note) {
}
