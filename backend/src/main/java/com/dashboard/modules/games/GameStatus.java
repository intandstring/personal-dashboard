package com.dashboard.modules.games;

import com.dashboard.core.lookup.LookupEntry;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "game_status")
public class GameStatus extends LookupEntry {

    /** Games in this status are what the Now Playing widget lists. */
    public static final String PLAYING = "PLAYING";

    protected GameStatus() {
    }
}
