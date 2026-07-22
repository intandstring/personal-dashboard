package com.dashboard.modules.watching;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WatchStatusRepository extends JpaRepository<WatchStatus, String> {

    List<WatchStatus> findAllByOrderBySortOrderAsc();
}
