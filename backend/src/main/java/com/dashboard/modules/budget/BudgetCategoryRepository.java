package com.dashboard.modules.budget;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetCategoryRepository extends JpaRepository<BudgetCategory, String> {

    List<BudgetCategory> findAllByOrderBySortOrderAsc();
}
