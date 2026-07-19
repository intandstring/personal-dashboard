package com.dashboard.modules.goals;

import java.time.Instant;

public record GoalProgressDto(
        Long id,
        Long goalId,
        double value,
        Instant loggedAt,
        String note) {

    static GoalProgressDto from(GoalProgress progress) {
        return new GoalProgressDto(
                progress.getId(),
                progress.getGoal().getId(),
                progress.getValue(),
                progress.getLoggedAt(),
                progress.getNote());
    }
}
