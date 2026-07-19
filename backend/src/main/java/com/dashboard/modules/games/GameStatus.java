package com.dashboard.modules.games;

import com.dashboard.core.lookup.LookupEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "game_status")
public class GameStatus extends LookupEntry {

    /** Games in this status are what the Now Playing widget lists. */
    public static final String PLAYING = "PLAYING";

    /**
     * What this status calls its end date ("Finished", "Dropped"), or null when
     * a game in this status has no end date at all.
     */
    @Column(name = "end_date_label", length = 32)
    private String endDateLabel;

    protected GameStatus() {
    }

    public String getEndDateLabel() {
        return endDateLabel;
    }

    public boolean hasEndDate() {
        return endDateLabel != null;
    }
}
