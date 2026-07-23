package com.dashboard.modules.watching;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * One streaming service a title is available on, for the "where to watch" line.
 *
 * @param logoPath TMDB's relative logo path — the frontend builds the CDN URL,
 *                 same as it does for posters, so no image bytes pass through us
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WatchProviderDto(String name, String logoPath) {
}
