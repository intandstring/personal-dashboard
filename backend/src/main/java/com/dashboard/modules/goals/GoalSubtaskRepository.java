package com.dashboard.modules.goals;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface GoalSubtaskRepository extends JpaRepository<GoalSubtask, Long> {

    List<GoalSubtask> findByGoalIdOrderBySortOrderAscIdAsc(Long goalId);

    long countByGoalId(Long goalId);

    long countByGoalIdAndDoneTrue(Long goalId);

    /** Highest sort_order in a goal, or null when it has no subtasks yet. */
    @Query("select max(s.sortOrder) from GoalSubtask s where s.goal.id = :goalId")
    Integer maxSortOrder(Long goalId);

    /**
     * Counts for every goal in one query, so listing goals stays a fixed number
     * of round trips rather than two per goal.
     */
    @Query("""
            select s.goal.id as goalId, count(s) as total,
                   sum(case when s.done then 1 else 0 end) as done
            from GoalSubtask s group by s.goal.id
            """)
    List<GoalSubtaskCount> countsByGoal();

    interface GoalSubtaskCount {
        Long getGoalId();

        long getTotal();

        long getDone();
    }
}
