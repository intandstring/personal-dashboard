package com.dashboard.modules.games;

import java.util.Set;

/**
 * The discovery feeds the Playing Next widget offers as tabs.
 *
 * <p>Unlike platforms and statuses these are <em>not</em> a lookup table: each
 * feed is a different IGDB query, so adding one is a code change either way and
 * a database row could never supply the query behind it. Same reasoning as
 * {@code WatchItem.MOVIE}/{@code TV} — values the app branches on are constants.
 */
public final class GameFeed {

    /** Released from now on, soonest first. */
    public static final String UPCOMING = "UPCOMING";
    /** Best-reviewed of the last six months. */
    public static final String TOP_RATED = "TOP_RATED";
    /** Most-viewed on IGDB right now. */
    public static final String POPULAR = "POPULAR";

    private static final Set<String> ALL = Set.of(UPCOMING, TOP_RATED, POPULAR);

    private GameFeed() {
    }

    public static boolean isKnown(String feed) {
        return ALL.contains(feed);
    }
}
