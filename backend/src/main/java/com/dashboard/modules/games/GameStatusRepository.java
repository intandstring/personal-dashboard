package com.dashboard.modules.games;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameStatusRepository extends JpaRepository<GameStatus, String> {

    List<GameStatus> findAllByOrderBySortOrderAsc();
}
