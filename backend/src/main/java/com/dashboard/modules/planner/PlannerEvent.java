package com.dashboard.modules.planner;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * One planner event. Times are optional: no start time means an all-day
 * event, and an end time requires a start. An all-day event may span days
 * via endDate (inclusive); a timed event stays single-day. All enforced in
 * the service and by DB checks.
 */
@Entity
@Table(name = "planner_event")
public class PlannerEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 32)
    private String category;

    @Column(nullable = false)
    private LocalDate date;

    /** Last day the event covers (inclusive); null for a single-day event. */
    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PlannerEvent() {
    }

    public PlannerEvent(String title, String category, LocalDate date, LocalDate endDate,
                        LocalTime startTime, LocalTime endTime, String notes) {
        this.title = title;
        this.category = category;
        this.date = date;
        this.endDate = endDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.notes = notes;
        this.createdAt = Instant.now();
    }

    public void update(String title, String category, LocalDate date, LocalDate endDate,
                       LocalTime startTime, LocalTime endTime, String notes) {
        this.title = title;
        this.category = category;
        this.date = date;
        this.endDate = endDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCategory() {
        return category;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
