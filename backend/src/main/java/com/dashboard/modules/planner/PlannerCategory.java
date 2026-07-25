package com.dashboard.modules.planner;

import com.dashboard.core.lookup.LookupEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "planner_category")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlannerCategory extends LookupEntry {

    /**
     * Named palette slot for calendar chips, resolved to a theme-appropriate
     * hex on the client. Required — the chip's color is the category.
     */
    @Column(nullable = false, length = 16)
    private String color;
}
