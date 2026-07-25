package com.dashboard.modules.goals;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "goal")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Goal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "target_value", nullable = false)
    private double targetValue;

    @Column(name = "current_value", nullable = false)
    private double currentValue;

    @Column(length = 32)
    private String unit;

    private LocalDate deadline;

    // Code validated against the goal_status lookup table.
    @Column(nullable = false, length = 16)
    private String status;

    public Goal(String title, String description, double targetValue, double currentValue,
                String unit, LocalDate deadline, String status) {
        this.title = title;
        this.description = description;
        this.targetValue = targetValue;
        this.currentValue = currentValue;
        this.unit = unit;
        this.deadline = deadline;
        this.status = status;
    }

    public void update(String title, String description, double targetValue, double currentValue,
                       String unit, LocalDate deadline, String status) {
        this.title = title;
        this.description = description;
        this.targetValue = targetValue;
        this.currentValue = currentValue;
        this.unit = unit;
        this.deadline = deadline;
        this.status = status;
    }

    public void recordProgress(double value) {
        this.currentValue = value;
    }

    /**
     * Restates progress as the share of subtasks ticked off, scaled to this
     * goal's own target so the progress bar and the chart keep their unit.
     * Called whenever a subtask is added, edited or removed.
     */
    public void recalculateFrom(long subtaskCount, long subtasksDone) {
        if (subtaskCount <= 0) {
            return;
        }
        double fraction = (double) subtasksDone / subtaskCount;
        this.currentValue = Math.round(targetValue * fraction * 100.0) / 100.0;
    }
}
