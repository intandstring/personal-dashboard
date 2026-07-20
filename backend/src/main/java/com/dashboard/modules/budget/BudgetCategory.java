package com.dashboard.modules.budget;

import com.dashboard.core.lookup.LookupEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "budget_category")
public class BudgetCategory extends LookupEntry {

    @Column(nullable = false, length = 64)
    private String icon;

    /** Income adds to the balance; everything else spends it. */
    @Column(name = "is_income", nullable = false)
    private boolean income;

    /**
     * Named palette slot for the expense pie, resolved to a theme-appropriate
     * hex on the client. NULL renders as the neutral gray.
     */
    @Column(length = 16)
    private String color;

    protected BudgetCategory() {
    }

    public String getIcon() {
        return icon;
    }

    public boolean isIncome() {
        return income;
    }

    public String getColor() {
        return color;
    }
}
