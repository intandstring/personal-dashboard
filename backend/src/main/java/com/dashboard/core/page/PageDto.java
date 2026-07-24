package com.dashboard.core.page;

import java.util.List;

/**
 * One page of upstream results, for the discovery feeds.
 *
 * <p>Lives in {@code core} because both the watching and games modules answer
 * the same shape and modules do not import each other. Deliberately minimal: a
 * page number and a total is everything a numbered pager needs, and neither
 * upstream gives a trustworthy total item count anyway (TMDB reports hundreds of
 * pages; we cap long before that).
 *
 * @param totalPages always at least 1, so a pager never renders zero pages
 */
public record PageDto<T>(List<T> results, int page, int totalPages) {

    /** The most pages any discovery feed will hand out. */
    public static final int MAX_PAGES = 5;

    /**
     * Clamps a requested page into range rather than rejecting it: a stale
     * bookmark or a filter change that shrinks the result set should land on a
     * real page instead of a 400.
     */
    public static int clampPage(Integer requested) {
        if (requested == null || requested < 1) {
            return 1;
        }
        return Math.min(requested, MAX_PAGES);
    }
}
