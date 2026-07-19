package com.dashboard.modules.goals;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GoalProgressRepository extends JpaRepository<GoalProgress, Long> {

    List<GoalProgress> findByGoalIdOrderByLoggedAtAsc(Long goalId);
}
