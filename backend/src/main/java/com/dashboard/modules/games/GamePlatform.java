package com.dashboard.modules.games;

import com.dashboard.core.lookup.LookupEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "game_platform")
public class GamePlatform extends LookupEntry {

    @Column(nullable = false, length = 64)
    private String icon;

    protected GamePlatform() {
    }

    public String getIcon() {
        return icon;
    }
}
