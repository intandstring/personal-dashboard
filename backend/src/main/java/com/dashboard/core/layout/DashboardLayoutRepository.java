package com.dashboard.core.layout;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DashboardLayoutRepository extends JpaRepository<DashboardLayoutEntry, Long> {

    Optional<DashboardLayoutEntry> findByWidgetKey(String widgetKey);
}
