package com.dashboard.modules.games;

import com.dashboard.core.lookup.LookupEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "game_status")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameStatus extends LookupEntry {

    /** Games in this status are what the Now Playing widget lists. */
    public static final String PLAYING = "PLAYING";

    /**
     * What this status calls its end date ("Finished", "Dropped"), or null when
     * a game in this status has no end date at all.
     */
    @Column(name = "end_date_label", length = 32)
    private String endDateLabel;

    /**
     * Whether a game in this status has a start date at all. False for the
     * backlog: a game you haven't started has no "Started" date to record.
     */
    @Column(name = "tracks_started", nullable = false)
    @Getter(AccessLevel.NONE) // reads as tracksStarted(), not isTracksStarted()
    private boolean tracksStarted = true;

    public boolean hasEndDate() {
        return endDateLabel != null;
    }

    public boolean tracksStarted() {
        return tracksStarted;
    }
}
