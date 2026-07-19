package com.dashboard.modules.games;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GamePlatformRepository extends JpaRepository<GamePlatform, String> {

    List<GamePlatform> findAllByOrderBySortOrderAsc();
}
