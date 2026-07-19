package com.dashboard.modules.games;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "game")
public class Game {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    // Codes validated against the game_platform / game_status lookup tables.
    @Column(length = 32)
    private String platform;

    @Column(nullable = false, length = 16)
    private String status;

    private Integer rating;

    @Column(name = "hours_played", nullable = false)
    private double hoursPlayed;

    @Column(name = "started_at")
    private LocalDate startedAt;

    // Finish date or drop date depending on status; see game_status.end_date_label.
    @Column(name = "ended_at")
    private LocalDate endedAt;

    @Column(columnDefinition = "text")
    private String notes;

    protected Game() {
    }

    public Game(String title, String platform, String status, Integer rating,
                double hoursPlayed, LocalDate startedAt, LocalDate endedAt, String notes) {
        this.title = title;
        this.platform = platform;
        this.status = status;
        this.rating = rating;
        this.hoursPlayed = hoursPlayed;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.notes = notes;
    }

    public void update(String title, String platform, String status, Integer rating,
                       double hoursPlayed, LocalDate startedAt, LocalDate endedAt, String notes) {
        this.title = title;
        this.platform = platform;
        this.status = status;
        this.rating = rating;
        this.hoursPlayed = hoursPlayed;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getPlatform() {
        return platform;
    }

    public String getStatus() {
        return status;
    }

    public Integer getRating() {
        return rating;
    }

    public double getHoursPlayed() {
        return hoursPlayed;
    }

    public LocalDate getStartedAt() {
        return startedAt;
    }

    public LocalDate getEndedAt() {
        return endedAt;
    }

    public String getNotes() {
        return notes;
    }
}
