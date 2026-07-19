package com.dashboard.modules.goals;

import java.time.LocalDate;

/**
 * {@code subtaskCount}/{@code subtasksDone} let the UI render the checklist
 * summary and hide direct progress logging without a second request per goal.
 */
public record GoalDto(
        Long id,
        String title,
        String description,
        double targetValue,
        double currentValue,
        String unit,
        LocalDate deadline,
        String status,
        long subtaskCount,
        long subtasksDone) {

    static GoalDto from(Goal goal, long subtaskCount, long subtasksDone) {
        return new GoalDto(
                goal.getId(),
                goal.getTitle(),
                goal.getDescription(),
                goal.getTargetValue(),
                goal.getCurrentValue(),
                goal.getUnit(),
                goal.getDeadline(),
                goal.getStatus(),
                subtaskCount,
                subtasksDone);
    }
}
