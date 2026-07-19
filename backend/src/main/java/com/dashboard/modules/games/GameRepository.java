package com.dashboard.modules.games;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameRepository extends JpaRepository<Game, Long> {

    List<Game> findByStatusOrderByTitleAsc(GameStatus status);

    List<Game> findAllByOrderByTitleAsc();
}
