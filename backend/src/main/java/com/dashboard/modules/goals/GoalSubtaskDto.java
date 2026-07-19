package com.dashboard.modules.goals;

public record GoalSubtaskDto(Long id, Long goalId, String title, boolean done, int sortOrder) {

    static GoalSubtaskDto from(GoalSubtask subtask) {
        return new GoalSubtaskDto(
                subtask.getId(),
                subtask.getGoal().getId(),
                subtask.getTitle(),
                subtask.isDone(),
                subtask.getSortOrder());
    }
}
