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
@Table(name = "goal_subtask")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GoalSubtask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goal_id")
    private Goal goal;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false)
    private boolean done;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public GoalSubtask(Goal goal, String title, boolean done, int sortOrder) {
        this.goal = goal;
        this.title = title;
        this.done = done;
        this.sortOrder = sortOrder;
        this.createdAt = Instant.now();
    }

    public void update(String title, boolean done) {
        this.title = title;
        this.done = done;
    }
}
