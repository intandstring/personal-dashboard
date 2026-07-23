package com.dashboard.modules.games;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;

/**
 * One IGDB search hit, normalised for the Add-game dialog.
 *
 * @param coverImageId IGDB image id, not a URL — the frontend builds the CDN
 *                     link so the table thumbnail and the dialog can request
 *                     different sizes of the same image
 * @param platformCode our own platform code, resolved from the result's IGDB
 *                     platform slugs via {@code game_platform.igdb_slug}; null
 *                     when nothing matches, leaving the user to pick
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GameSearchResultDto(
        Integer igdbId,
        String name,
        LocalDate releasedAt,
        String coverImageId,
        String platformCode,
        Double igdbRating,
        String developer) {
}
