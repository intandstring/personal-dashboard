package com.dashboard.modules.goals;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "goal_progress")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GoalProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goal_id")
    private Goal goal;

    @Column(nullable = false)
    private double value;

    @Column(name = "logged_at", nullable = false)
    private Instant loggedAt;

    @Column(columnDefinition = "text")
    private String note;

    public GoalProgress(Goal goal, double value, String note) {
        this.goal = goal;
        this.value = value;
        this.note = note;
        this.loggedAt = Instant.now();
    }
}
