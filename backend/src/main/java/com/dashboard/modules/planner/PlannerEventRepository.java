package com.dashboard.modules.planner;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlannerEventRepository extends JpaRepository<PlannerEvent, Long> {

    /**
     * Every event that overlaps the range — a multi-day event starting before
     * {@code from} but running into it still belongs on the calendar, so the
     * test is overlap (starts on or before {@code to}, ends on or after
     * {@code from}), not containment. A single-day event's end is its date.
     *
     * <p>Agenda order: by day, all-day events (NULL start) before timed ones —
     * derived queries can't express NULLS FIRST, hence JPQL.
     */
    @Query("""
            SELECT e FROM PlannerEvent e
            WHERE e.date <= :to AND COALESCE(e.endDate, e.date) >= :from
            ORDER BY e.date ASC, e.startTime ASC NULLS FIRST, e.id ASC
            """)
    List<PlannerEvent> findInRange(@Param("from") LocalDate from, @Param("to") LocalDate to);

    /**
     * Every event, in the same agenda order — the Schedule widget lists the whole
     * calendar rather than a window, and a personal planner stays small enough
     * that paging it would cost more than it saves.
     */
    @Query("""
            SELECT e FROM PlannerEvent e
            ORDER BY e.date ASC, e.startTime ASC NULLS FIRST, e.id ASC
            """)
    List<PlannerEvent> findAllOrdered();
}
