package com.dashboard.modules.games;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameRepository extends JpaRepository<Game, Long> {

    List<Game> findByStatusOrderByTitleAsc(String status);

    List<Game> findAllByOrderByTitleAsc();

    /** Backs the "already in your library" check; see the partial unique index. */
    boolean existsByIgdbId(Integer igdbId);
}
