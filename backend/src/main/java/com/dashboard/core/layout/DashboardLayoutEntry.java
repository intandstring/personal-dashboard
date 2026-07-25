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

@Entity
@Table(name = "dashboard_layout")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DashboardLayoutEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "widget_key", nullable = false, unique = true, length = 64)
    private String widgetKey;

    @Column(name = "pane_id", nullable = false)
    private Long paneId;

    @Column(nullable = false)
    private int x;

    @Column(nullable = false)
    private int y;

    @Column(nullable = false)
    private int w;

    @Column(nullable = false)
    private int h;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public DashboardLayoutEntry(String widgetKey, Long paneId, int x, int y, int w, int h,
            boolean enabled) {
        this.widgetKey = widgetKey;
        this.paneId = paneId;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.enabled = enabled;
        this.updatedAt = Instant.now();
    }

    public void update(Long paneId, int x, int y, int w, int h, boolean enabled) {
        this.paneId = paneId;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.enabled = enabled;
        this.updatedAt = Instant.now();
    }
}
