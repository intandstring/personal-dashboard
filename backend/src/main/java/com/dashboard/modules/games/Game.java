package com.dashboard.modules.games;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

    @Enumerated(EnumType.STRING)
    @Column(length = 64)
    private GamePlatform platform;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private GameStatus status;

    private Integer rating;

    @Column(name = "hours_played", nullable = false)
    private double hoursPlayed;

    @Column(name = "started_at")
    private LocalDate startedAt;

    @Column(name = "finished_at")
    private LocalDate finishedAt;

    @Column(columnDefinition = "text")
    private String notes;

    protected Game() {
    }

    public Game(String title, GamePlatform platform, GameStatus status, Integer rating,
                double hoursPlayed, LocalDate startedAt, LocalDate finishedAt, String notes) {
        this.title = title;
        this.platform = platform;
        this.status = status;
        this.rating = rating;
        this.hoursPlayed = hoursPlayed;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.notes = notes;
    }

    public void update(String title, GamePlatform platform, GameStatus status, Integer rating,
                       double hoursPlayed, LocalDate startedAt, LocalDate finishedAt, String notes) {
        this.title = title;
        this.platform = platform;
        this.status = status;
        this.rating = rating;
        this.hoursPlayed = hoursPlayed;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public GamePlatform getPlatform() {
        return platform;
    }

    public GameStatus getStatus() {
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

    public LocalDate getFinishedAt() {
        return finishedAt;
    }

    public String getNotes() {
        return notes;
    }
}
