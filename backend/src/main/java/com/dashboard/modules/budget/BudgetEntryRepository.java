package com.dashboard.modules.budget;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetEntryRepository extends JpaRepository<BudgetEntry, Long> {

    List<BudgetEntry> findByDateBetweenOrderByDateDescIdDesc(LocalDate from, LocalDate to);
}
