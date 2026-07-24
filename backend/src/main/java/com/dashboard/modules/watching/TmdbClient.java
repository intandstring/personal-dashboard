package com.dashboard.modules.watching;

import com.dashboard.core.error.NotConfiguredException;
import com.dashboard.core.error.UpstreamException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * The dashboard's only door to TMDB. Shaped like {@code OpenMeteoClient}: every
 * failure — network, non-2xx, unparseable body — surfaces as
 * {@link UpstreamException} (502), and the base URL is a property so tests can
 * point at a stub.
 *
 * <p>Unlike Open-Meteo this upstream needs a key. It is read from configuration,
 * only ever sent to TMDB, and never returned in a response; a blank key raises
 * {@link NotConfiguredException} (503) rather than sending a doomed request.
 */
@Component
public class TmdbClient {

    private final RestClient client;
    private final String apiKey;

    public TmdbClient(@Value("${tmdb.base-url:https://api.themoviedb.org}") String baseUrl,
                      @Value("${tmdb.api-key:}") String apiKey) {
        this.client = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    private void requireConfigured() {
        if (!isConfigured()) {
            throw new NotConfiguredException(
                    "Title search needs a TMDB API key — set TMDB_API_KEY (see DEPLOY.md)");
        }
    }

    /**
     * Films and series in one call. People are filtered out: {@code search/multi}
     * happily returns actors, which have nothing to watch.
     */
    public List<MediaSearchResultDto> search(String query) {
        requireConfigured();
        MultiSearchResponse response;
        try {
            response = client.get()
                    .uri(uri -> uri.path("/3/search/multi")
                            .queryParam("api_key", apiKey)
                            .queryParam("query", query)
                            .queryParam("include_adult", false)
                            .build())
                    .retrieve()
                    .body(MultiSearchResponse.class);
        } catch (RestClientException e) {
            throw new UpstreamException("Title search is unavailable", e);
        }
        return toResults(response, null, "Title search returned an unexpected response");
    }

    /**
     * What's popular this week. {@code mediaType} narrows it to films or series;
     * null asks for both, which is TMDB's own {@code /trending/all}. Same
     * normalised shape as {@link #search}, people removed.
     */
    public List<MediaSearchResultDto> trending(String mediaType, int page) {
        requireConfigured();
        String segment = segmentFor(mediaType);
        MultiSearchResponse response;
        try {
            response = client.get()
                    .uri(uri -> uri.path("/3/trending/{type}/week")
                            .queryParam("api_key", apiKey)
                            .queryParam("page", page)
                            .build(segment))
                    .retrieve()
                    .body(MultiSearchResponse.class);
        } catch (RestClientException e) {
            throw new UpstreamException("Trending is unavailable", e);
        }
        // Trending results carry their own media_type, so no fallback is needed.
        return toResults(response, null, "Trending returned an unexpected response");
    }

    /**
     * TMDB's all-time best-reviewed, which — unlike trending — has no combined
     * endpoint: films and series are separate lists, so a caller wanting both
     * asks twice and merges. The rows also arrive <em>without</em> a
     * {@code media_type}, so the type is supplied from the endpoint we called.
     */
    public List<MediaSearchResultDto> topRated(String mediaType, int page) {
        requireConfigured();
        String segment = WatchItem.MOVIE.equals(mediaType) ? "movie" : "tv";
        String resolved = WatchItem.MOVIE.equals(mediaType) ? WatchItem.MOVIE : WatchItem.TV;
        MultiSearchResponse response;
        try {
            response = client.get()
                    .uri(uri -> uri.path("/3/{type}/top_rated")
                            .queryParam("api_key", apiKey)
                            .queryParam("page", page)
                            .build(segment))
                    .retrieve()
                    .body(MultiSearchResponse.class);
        } catch (RestClientException e) {
            throw new UpstreamException("Top rated is unavailable", e);
        }
        return toResults(response, resolved, "Top rated returned an unexpected response");
    }

    /** TMDB's path segment for a media type; null means "both". */
    private static String segmentFor(String mediaType) {
        if (WatchItem.MOVIE.equals(mediaType)) {
            return "movie";
        }
        return WatchItem.TV.equals(mediaType) ? "tv" : "all";
    }

    private static List<MediaSearchResultDto> toResults(
            MultiSearchResponse response, String fallbackMediaType, String onNull) {
        if (response == null || response.results() == null) {
            throw new UpstreamException(onNull, null);
        }
        List<MediaSearchResultDto> results = new ArrayList<>();
        for (MultiSearchResponse.Result raw : response.results()) {
            MediaSearchResultDto dto = toDto(raw, fallbackMediaType);
            if (dto != null) {
                results.add(dto);
            }
        }
        return results;
    }

    /**
     * Season count plus the per-season episode counts for a series, both from
     * the one {@code /tv/{id}} response, so a freshly picked show can display
     * "S1 of 4" and later roll "+1 episode" into the next season without asking
     * TMDB again. Specials (season 0) are dropped — they aren't part of the run.
     */
    public SeriesInfo seriesInfo(int tmdbId) {
        requireConfigured();
        TvDetailsResponse response;
        try {
            response = client.get()
                    .uri(uri -> uri.path("/3/tv/{id}")
                            .queryParam("api_key", apiKey)
                            .build(tmdbId))
                    .retrieve()
                    .body(TvDetailsResponse.class);
        } catch (RestClientException e) {
            throw new UpstreamException("Series lookup is unavailable", e);
        }
        if (response == null) {
            return new SeriesInfo(null, Map.of(), null);
        }
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        if (response.seasons() != null) {
            for (TvDetailsResponse.Season season : response.seasons()) {
                if (season.seasonNumber() != null && season.seasonNumber() > 0
                        && season.episodeCount() != null && season.episodeCount() > 0) {
                    counts.put(season.seasonNumber(), season.episodeCount());
                }
            }
        }
        return new SeriesInfo(response.numberOfSeasons(), counts, hasEnded(response.status()));
    }

    /**
     * TMDB reports "Returning Series", "Ended", "Canceled", "In Production" and
     * friends; only the last two of those first three mean the show is over.
     * Null when TMDB says nothing, so "unknown" stays distinct from "still running".
     */
    private static Boolean hasEnded(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return "Ended".equalsIgnoreCase(status) || "Canceled".equalsIgnoreCase(status)
                || "Cancelled".equalsIgnoreCase(status);
    }

    /**
     * Where a title streams in the given region, from TMDB's JustWatch feed.
     * Only flat-rate (subscription) providers — rent/buy is a different question
     * than "what can I put on tonight". Availability is region-specific and
     * changes constantly, which is why the caller fetches it live rather than
     * storing it.
     */
    public List<WatchProviderDto> watchProviders(String mediaType, int tmdbId, String region) {
        requireConfigured();
        String path = WatchItem.MOVIE.equals(mediaType) ? "movie" : "tv";
        ProvidersResponse response;
        try {
            response = client.get()
                    .uri(uri -> uri.path("/3/{type}/{id}/watch/providers")
                            .queryParam("api_key", apiKey)
                            .build(path, tmdbId))
                    .retrieve()
                    .body(ProvidersResponse.class);
        } catch (RestClientException e) {
            throw new UpstreamException("Watch providers are unavailable", e);
        }
        if (response == null || response.results() == null) {
            return List.of();
        }
        ProvidersResponse.Region regional = response.results().get(region);
        if (regional == null || regional.flatrate() == null) {
            return List.of();
        }
        return regional.flatrate().stream()
                .map(p -> new WatchProviderDto(p.providerName(), p.logoPath()))
                .toList();
    }

    /**
     * Returns null for anything that isn't a film or a series (i.e. people).
     *
     * @param fallbackMediaType used when the row carries no {@code media_type} —
     *                          the top-rated lists don't. Null for the mixed
     *                          endpoints, where an absent type means "person"
     *                          and the row should be dropped.
     */
    private static MediaSearchResultDto toDto(
            MultiSearchResponse.Result raw, String fallbackMediaType) {
        String mediaType = switch (raw.mediaType() == null ? "" : raw.mediaType()) {
            case "movie" -> WatchItem.MOVIE;
            case "tv" -> WatchItem.TV;
            default -> fallbackMediaType;
        };
        if (mediaType == null) {
            return null;
        }
        boolean isMovie = WatchItem.MOVIE.equals(mediaType);
        String title = isMovie ? raw.title() : raw.name();
        if (title == null || title.isBlank()) {
            return null;
        }
        return new MediaSearchResultDto(
                raw.id(),
                mediaType,
                title,
                year(isMovie ? raw.releaseDate() : raw.firstAirDate()),
                raw.posterPath(),
                raw.overview(),
                // A title with no votes yet reports 0.0; treat that as "no score".
                raw.voteAverage() == null || raw.voteAverage() == 0.0 ? null : raw.voteAverage());
    }

    /**
     * TMDB dates are {@code yyyy-MM-dd}, but an unreleased title can carry an
     * empty string — hence the leading-4-digits check rather than a parse.
     */
    private static Integer year(String date) {
        if (date == null || date.length() < 4) {
            return null;
        }
        try {
            return Integer.valueOf(date.substring(0, 4));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Season count, per-season episode counts keyed by season number, and
     * whether the series has finished airing (null when TMDB doesn't say).
     */
    public record SeriesInfo(
            Integer totalSeasons, Map<Integer, Integer> episodeCounts, Boolean seriesEnded) {}

    // Raw upstream shapes, flattened above.

    @JsonIgnoreProperties(ignoreUnknown = true)
    record MultiSearchResponse(List<Result> results) {

        @JsonIgnoreProperties(ignoreUnknown = true)
        record Result(
                Integer id,
                @JsonProperty("media_type") String mediaType,
                String title,                                  // films
                String name,                                   // series
                @JsonProperty("release_date") String releaseDate,
                @JsonProperty("first_air_date") String firstAirDate,
                @JsonProperty("poster_path") String posterPath,
                @JsonProperty("vote_average") Double voteAverage,
                String overview) {}
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TvDetailsResponse(
            @JsonProperty("number_of_seasons") Integer numberOfSeasons,
            String status,
            List<Season> seasons) {

        @JsonIgnoreProperties(ignoreUnknown = true)
        record Season(
                @JsonProperty("season_number") Integer seasonNumber,
                @JsonProperty("episode_count") Integer episodeCount) {}
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProvidersResponse(Map<String, Region> results) {

        @JsonIgnoreProperties(ignoreUnknown = true)
        record Region(List<Provider> flatrate) {

            @JsonIgnoreProperties(ignoreUnknown = true)
            record Provider(
                    @JsonProperty("provider_name") String providerName,
                    @JsonProperty("logo_path") String logoPath) {}
        }
    }
}
