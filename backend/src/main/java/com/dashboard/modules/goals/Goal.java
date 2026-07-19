package com.dashboard.modules.goals;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "goal")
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

    protected Goal() {
    }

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

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public double getTargetValue() {
        return targetValue;
    }

    public double getCurrentValue() {
        return currentValue;
    }

    public String getUnit() {
        return unit;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public String getStatus() {
        return status;
    }
}
