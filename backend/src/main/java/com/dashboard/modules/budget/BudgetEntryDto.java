package com.dashboard.modules.budget;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BudgetEntryDto(
        Long id,
        String category,
        BigDecimal amount,
        LocalDate date,
        String note) {

    static BudgetEntryDto from(BudgetEntry entry) {
        return new BudgetEntryDto(
                entry.getId(), entry.getCategory(), entry.getAmount(),
                entry.getDate(), entry.getNote());
    }
}
