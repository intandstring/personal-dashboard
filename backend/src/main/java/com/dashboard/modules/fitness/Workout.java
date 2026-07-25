package com.dashboard.modules.fitness;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workout")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Workout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false, length = 32)
    private String type;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    /** Optional time of day the workout was done; null when not recorded. */
    @Column(name = "start_time")
    private LocalTime startTime;

    @Column
    private Double amount;

    @Column(columnDefinition = "text")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Workout(LocalDate date, String type, int durationMinutes, LocalTime startTime,
                   Double amount, String notes) {
        this.date = date;
        this.type = type;
        this.durationMinutes = durationMinutes;
        this.startTime = startTime;
        this.amount = amount;
        this.notes = notes;
        this.createdAt = Instant.now();
    }

    public void update(LocalDate date, String type, int durationMinutes, LocalTime startTime,
                       Double amount, String notes) {
        this.date = date;
        this.type = type;
        this.durationMinutes = durationMinutes;
        this.startTime = startTime;
        this.amount = amount;
        this.notes = notes;
    }
}
