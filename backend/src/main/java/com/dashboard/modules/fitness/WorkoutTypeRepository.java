package com.dashboard.modules.fitness;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkoutTypeRepository extends JpaRepository<WorkoutType, String> {

    List<WorkoutType> findAllByOrderBySortOrderAsc();
}
