package com.dashboard.modules.watching;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WatchItemRepository extends JpaRepository<WatchItem, Long> {

    List<WatchItem> findAllByOrderByTitleAsc();

    List<WatchItem> findByStatusOrderByTitleAsc(String status);

    /** Backs the "already on your list" check; see the partial unique index. */
    boolean existsByMediaTypeAndTmdbId(String mediaType, Integer tmdbId);
}
