package com.dashboard.modules.fitness;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorkoutTypeDto(
        String code, String label, String icon, String amountUnit, boolean isDefault) {

    static WorkoutTypeDto from(WorkoutType type) {
        return new WorkoutTypeDto(
                type.getCode(), type.getLabel(), type.getIcon(), type.getAmountUnit(),
                type.isDefault());
    }
}
