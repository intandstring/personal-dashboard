package com.dashboard.modules.games;

import com.dashboard.core.lookup.LookupEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "game_platform")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GamePlatform extends LookupEntry {

    @Column(nullable = false, length = 64)
    private String icon;

    /**
     * The IGDB platform slug this row corresponds to, so a search result can
     * pre-select a platform. Null means "never auto-selected" — the mapping is
     * data, so a new console is an INSERT rather than a code change.
     */
    @Column(name = "igdb_slug", length = 64)
    private String igdbSlug;
}
