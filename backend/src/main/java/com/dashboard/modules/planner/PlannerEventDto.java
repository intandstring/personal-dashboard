package com.dashboard.modules.planner;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.time.LocalTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PlannerEventDto(
        Long id,
        String title,
        String category,
        LocalDate date,
        LocalDate endDate,
        LocalTime startTime,
        LocalTime endTime,
        String notes) {

    static PlannerEventDto from(PlannerEvent event) {
        return new PlannerEventDto(
                event.getId(), event.getTitle(), event.getCategory(), event.getDate(), event.getEndDate(),
                event.getStartTime(), event.getEndTime(), event.getNotes());
    }
}
