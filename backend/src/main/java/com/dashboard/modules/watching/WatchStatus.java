package com.dashboard.modules.watching;

import com.dashboard.core.lookup.LookupEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "watch_status")
public class WatchStatus extends LookupEntry {

    /** Only items in this status show episode progress in the widget. */
    public static final String WATCHING = "WATCHING";

    /**
     * What this status calls its end date ("Finished", "Dropped"), or null when
     * an item in this status has no end date at all — the same rule the game
     * statuses use, so which statuses carry a date stays data rather than code.
     */
    @Column(name = "end_date_label", length = 32)
    private String endDateLabel;

    protected WatchStatus() {
    }

    public String getEndDateLabel() {
        return endDateLabel;
    }

    public boolean hasEndDate() {
        return endDateLabel != null;
    }
}
