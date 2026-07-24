package com.dashboard.core.lookup;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * Shared shape of every lookup table's repository: keyed by {@code code}, read
 * back in display order. Every module's `*Repository` (game status, game
 * platform, workout type, goal status, watch status, planner category, budget
 * category) extends this with an otherwise-empty body.
 */
@NoRepositoryBean
public interface LookupRepository<T extends LookupEntry> extends JpaRepository<T, String> {

    List<T> findAllByOrderBySortOrderAsc();
}
