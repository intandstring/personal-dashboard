package com.dashboard.modules.watching;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * One TMDB search hit, already normalised: TMDB returns films and series with
 * different field names ({@code title}/{@code name},
 * {@code release_date}/{@code first_air_date}), and the client flattens both
 * into this one shape so the frontend never branches on media type to read a
 * result.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MediaSearchResultDto(
        Integer tmdbId,
        String mediaType,   // MOVIE or TV, matching WatchItem's constants
        String title,
        Integer releaseYear,
        String posterPath,
        String overview,
        Double voteAverage) {   // TMDB community score 0–10, null when unrated
}
