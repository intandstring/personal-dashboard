package com.dashboard.modules.budget;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record BudgetCategoryDto(
        String code, String label, String icon, boolean isIncome, String color,
        boolean isDefault) {

    static BudgetCategoryDto from(BudgetCategory category) {
        return new BudgetCategoryDto(
                category.getCode(), category.getLabel(), category.getIcon(),
                category.isIncome(), category.getColor(), category.isDefault());
    }
}
