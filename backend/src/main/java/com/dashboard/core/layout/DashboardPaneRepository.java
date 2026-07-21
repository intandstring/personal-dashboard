package com.dashboard.core.layout;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DashboardPaneRepository extends JpaRepository<DashboardPane, Long> {

    List<DashboardPane> findAllByOrderBySortOrderAscIdAsc();

    /** Highest sort_order, or null when there are no panes yet. */
    @Query("select max(p.sortOrder) from DashboardPane p")
    Integer maxSortOrder();
}
