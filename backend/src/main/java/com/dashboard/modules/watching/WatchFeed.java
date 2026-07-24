package com.dashboard.modules.watching;

import java.util.Set;

/**
 * The discovery feeds the Discover widget offers as tabs.
 *
 * <p>Constants rather than a lookup table for the same reason as
 * {@code GameFeed}: each is a different TMDB endpoint, so adding one is a code
 * change either way and a database row could not supply the query behind it.
 */
public final class WatchFeed {

    /** Popular this week, films and series together or narrowed by type. */
    public static final String TRENDING = "TRENDING";
    /** TMDB's all-time best reviewed. */
    public static final String TOP_RATED = "TOP_RATED";

    private static final Set<String> ALL = Set.of(TRENDING, TOP_RATED);

    private WatchFeed() {
    }

    public static boolean isKnown(String feed) {
        return ALL.contains(feed);
    }
}
