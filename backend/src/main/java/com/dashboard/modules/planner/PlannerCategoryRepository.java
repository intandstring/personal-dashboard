package com.dashboard.modules.planner;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlannerCategoryRepository extends JpaRepository<PlannerCategory, String> {

    List<PlannerCategory> findAllByOrderBySortOrderAsc();
}
