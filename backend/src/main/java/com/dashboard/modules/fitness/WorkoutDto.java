package com.dashboard.modules.fitness;

import java.time.Instant;
import java.time.LocalDate;

public record WorkoutDto(
        Long id,
        LocalDate date,
        String type,
        int durationMinutes,
        String notes,
        Instant createdAt) {

    static WorkoutDto from(Workout workout) {
        return new WorkoutDto(
                workout.getId(),
                workout.getDate(),
                workout.getType(),
                workout.getDurationMinutes(),
                workout.getNotes(),
                workout.getCreatedAt());
    }
}
