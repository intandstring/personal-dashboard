package com.dashboard.modules.fitness;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record WorkoutDto(
        Long id,
        LocalDate date,
        String type,
        int durationMinutes,
        LocalTime startTime,
        Double amount,
        String notes,
        Instant createdAt) {

    static WorkoutDto from(Workout workout) {
        return new WorkoutDto(
                workout.getId(),
                workout.getDate(),
                workout.getType(),
                workout.getDurationMinutes(),
                workout.getStartTime(),
                workout.getAmount(),
                workout.getNotes(),
                workout.getCreatedAt());
    }
}
