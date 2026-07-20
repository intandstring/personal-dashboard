package com.dashboard.modules.planner;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlannerEventRepository extends JpaRepository<PlannerEvent, Long> {

    /**
     * Agenda order: by day, all-day events (NULL start) before timed ones —
     * derived queries can't express NULLS FIRST, hence JPQL.
     */
    @Query("""
            SELECT e FROM PlannerEvent e
            WHERE e.date BETWEEN :from AND :to
            ORDER BY e.date ASC, e.startTime ASC NULLS FIRST, e.id ASC
            """)
    List<PlannerEvent> findInRange(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
