package com.dashboard.modules.goals;

import java.time.LocalDate;

public record GoalDto(
        Long id,
        String title,
        String description,
        double targetValue,
        double currentValue,
        String unit,
        LocalDate deadline,
        GoalStatus status) {

    static GoalDto from(Goal goal) {
        return new GoalDto(
                goal.getId(),
                goal.getTitle(),
                goal.getDescription(),
                goal.getTargetValue(),
                goal.getCurrentValue(),
                goal.getUnit(),
                goal.getDeadline(),
                goal.getStatus());
    }
}
