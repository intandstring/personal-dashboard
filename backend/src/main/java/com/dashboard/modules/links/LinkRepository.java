package com.dashboard.modules.links;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LinkRepository extends JpaRepository<Link, Long> {

    /**
     * Alphabetical (case-insensitive); fetch-join tags so listing is one query.
     * No `distinct` here on purpose: Hibernate 6 already de-duplicates fetch-joined
     * roots, and Postgres rejects SELECT DISTINCT whose ORDER BY expression
     * (lower(name)) isn't in the select list.
     */
    @Query("select l from Link l left join fetch l.tags order by lower(l.name)")
    List<Link> findAllOrdered();
}
