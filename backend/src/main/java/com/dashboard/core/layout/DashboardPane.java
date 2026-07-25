package com.dashboard.core.layout;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A dashboard page grouping widgets; user-created, renamable, deletable. */
@Entity
@Table(name = "dashboard_pane")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DashboardPane {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String name;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public DashboardPane(String name, int sortOrder) {
        this.name = name;
        this.sortOrder = sortOrder;
        this.createdAt = Instant.now();
    }

    public void update(String name) {
        this.name = name;
    }

    public void moveTo(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
