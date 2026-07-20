package com.dashboard.modules.planner;

public record PlannerCategoryDto(String code, String label, String color, boolean isDefault) {

    static PlannerCategoryDto from(PlannerCategory category) {
        return new PlannerCategoryDto(
                category.getCode(), category.getLabel(), category.getColor(), category.isDefault());
    }
}
