package com.dashboard.modules.fitness;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkoutRepository extends JpaRepository<Workout, Long> {

    List<Workout> findByDateBetweenOrderByDateAsc(LocalDate from, LocalDate to);
}
