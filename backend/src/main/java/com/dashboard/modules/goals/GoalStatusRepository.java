package com.dashboard.modules.goals;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GoalStatusRepository extends JpaRepository<GoalStatus, String> {

    List<GoalStatus> findAllByOrderBySortOrderAsc();
}
