package com.dashboard.modules.games;

import com.dashboard.core.error.UpstreamException;
import com.dashboard.core.page.PageDto;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * The dashboard's only door to IGDB. Same shape as {@code OpenMeteoClient} —
 * failures become {@link UpstreamException} (502), the base URL is a property
 * so tests can point at a stub — with two IGDB-specific wrinkles:
 *
 * <ul>
 *   <li>Queries are written in <b>Apicalypse</b>, IGDB's own language, and sent
 *       as a plain-text POST body rather than as JSON or query parameters.</li>
 *   <li>Auth is a Twitch bearer token that can be revoked before it expires, so
 *       a 401 buys exactly one refresh-and-retry.</li>
 * </ul>
 */
@Component
public class IgdbClient {

    private static final int SEARCH_LIMIT = 8;
    /** IGDB caps query length; a search box has no business exceeding this. */
    private static final int MAX_QUERY_LENGTH = 100;
    /**
     * One page of a discovery grid.
     *
     * <p>Feeds fetch {@link #FEED_POOL} — every page at once — rather than a
     * page per request: IGDB's free tier allows 4 requests a second, and paging
     * upstream would spend a call every time the user clicks "next" for results
     * that barely change. One call covers the whole pager, and the service
     * slices it.
     */
    static final int FEED_PAGE_SIZE = 12;
    /** Every page of a feed, fetched in one call. */
    static final int FEED_POOL = FEED_PAGE_SIZE * PageDto.MAX_PAGES;
    /** Popularity ids fetched before filtering, so the pages still fill up. */
    private static final int POPULARITY_POOL = FEED_POOL;

    /**
     * The field list every game query asks for, so a search hit and a discovery
     * hit carry exactly the same information and map through one {@link #toGame}.
     */
    private static final String GAME_FIELDS =
            "fields name,first_release_date,cover.image_id,platforms.slug,"
                    + "aggregated_rating,involved_companies.company.name,"
                    + "involved_companies.developer; ";

    /**
     * IGDB's game_type 0 is "main game" — without it the feeds fill up with DLC,
     * expansions and bundles, which aren't things you'd add to a library.
     *
     * <p>This is {@code game_type}, not the older {@code category}: IGDB retired
     * that field, and the sharp edge is that filtering on it does not error — it
     * silently matches nothing, so the feed comes back empty rather than broken.
     */
    private static final String MAIN_GAMES_ONLY = "game_type = 0";

    private final RestClient client;
    private final IgdbTokenProvider tokens;
    private final Clock clock;

    @Autowired
    public IgdbClient(@Value("${igdb.base-url:https://api.igdb.com}") String baseUrl,
                      IgdbTokenProvider tokens) {
        this(baseUrl, tokens, Clock.systemUTC());
    }

    IgdbClient(String baseUrl, IgdbTokenProvider tokens, Clock clock) {
        this.client = RestClient.builder().baseUrl(baseUrl).build();
        this.tokens = tokens;
        this.clock = clock;
    }

    public boolean isConfigured() {
        return tokens.isConfigured();
    }

    public List<IgdbGame> search(String query) {
        tokens.requireConfigured();
        String body = apicalypse(query);
        try {
            return games(body);
        } catch (RestClientException e) {
            throw new UpstreamException("Game search is unavailable", e);
        }
    }

    /**
     * Games released from now on, soonest first — the "what's coming" feed.
     * A cover is required: a grid of placeholders isn't worth showing, and
     * unannounced titles rarely have art yet.
     */
    public List<IgdbGame> upcoming(List<String> platformSlugs) {
        long now = clock.instant().getEpochSecond();
        return feed("where first_release_date > " + now + " & " + MAIN_GAMES_ONLY
                + " & cover != null" + platformFilter(platformSlugs)
                + "; sort first_release_date asc; ");
    }

    /**
     * The best-reviewed games of the last six months. A minimum review count
     * keeps a single glowing review from topping the list.
     */
    public List<IgdbGame> topRated(List<String> platformSlugs) {
        long now = clock.instant().getEpochSecond();
        long sixMonthsAgo = clock.instant().minus(Duration.ofDays(182)).getEpochSecond();
        return feed("where aggregated_rating != null & aggregated_rating_count >= 3"
                + " & first_release_date > " + sixMonthsAgo
                + " & first_release_date <= " + now
                + " & " + MAIN_GAMES_ONLY + platformFilter(platformSlugs)
                + "; sort aggregated_rating desc; ");
    }

    /**
     * What people are actually looking at on IGDB right now. Unlike the other
     * two feeds this costs two calls: popularity lives on its own endpoint and
     * returns bare game ids, so the games themselves are a second lookup, and
     * IGDB returns those in id order — the popularity order is restored here.
     *
     * <p>The id pool is deliberately larger than the grid: the platform filter
     * is applied on the second call, so asking for exactly a screenful would
     * leave a half-empty grid as soon as anything is filtered out.
     */
    public List<IgdbGame> popular(List<String> platformSlugs) {
        tokens.requireConfigured();
        String body = "fields game_id,value; where popularity_type = 1; sort value desc; limit "
                + POPULARITY_POOL + ";";
        try {
            List<Integer> ids = withRetry(
                    () -> post("/v4/popularity_primitives", body, PopularityResponse[].class))
                    .stream()
                    .map(PopularityResponse::gameId)
                    .filter(java.util.Objects::nonNull)
                    .toList();
            if (ids.isEmpty()) {
                return List.of();
            }
            String idList = ids.stream().map(String::valueOf).collect(Collectors.joining(","));
            List<IgdbGame> games = games("where id = (" + idList + ") & " + MAIN_GAMES_ONLY
                    + platformFilter(platformSlugs) + "; " + GAME_FIELDS
                    + "limit " + POPULARITY_POOL + ";");
            Map<Integer, IgdbGame> byId = games.stream()
                    .collect(Collectors.toMap(IgdbGame::id, g -> g, (a, b) -> a));
            return ids.stream()
                    .map(byId::get)
                    .filter(java.util.Objects::nonNull)
                    .limit(FEED_POOL)
                    .toList();
        } catch (RestClientException e) {
            throw new UpstreamException("Game discovery is unavailable", e);
        }
    }

    /**
     * Restricts a feed to games available on at least one of the given IGDB
     * platform slugs — {@code (...)} is Apicalypse's "any of". A game on both a
     * console and PC still matches, which is the point: what matters is whether
     * you can play it, not whether it is exclusive. Games on none of them —
     * mobile-only titles, say — drop out.
     *
     * <p>An empty selection means no filter rather than no results: an empty
     * grid is a worse answer to "show me everything" than the whole list.
     */
    static String platformFilter(List<String> platformSlugs) {
        if (platformSlugs == null || platformSlugs.isEmpty()) {
            return "";
        }
        String quoted = platformSlugs.stream()
                // Slugs come from our own lookup table, but they are still
                // interpolated into a quoted string — escape as the search does.
                .map(s -> "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"")
                .collect(Collectors.joining(","));
        return " & platforms.slug = (" + quoted + ")";
    }

    /** Shared tail of the single-call feeds: fields, limit, and error wrapping. */
    private List<IgdbGame> feed(String filterAndSort) {
        tokens.requireConfigured();
        String body = filterAndSort + GAME_FIELDS + "limit " + FEED_POOL + ";";
        try {
            return games(body);
        } catch (RestClientException e) {
            throw new UpstreamException("Game discovery is unavailable", e);
        }
    }

    private List<IgdbGame> games(String body) {
        return withRetry(() -> post("/v4/games", body, IgdbGameResponse[].class))
                .stream().map(IgdbClient::toGame).toList();
    }

    /**
     * How long a game normally takes to beat, in whole hours, from IGDB's
     * separate time-to-beat endpoint (keyed by game id, so it can't ride along
     * with the search). Best-effort: it's a nicety filled in when the user picks
     * a game, so anything short of a clean answer — unconfigured, a network
     * blip, no data — returns null rather than failing the pick.
     */
    public Integer timeToBeat(int gameId) {
        if (!tokens.isConfigured()) {
            return null;
        }
        String body = "where game_id = " + gameId + "; fields normally; limit 1;";
        try {
            List<TimeToBeatResponse> rows = withRetry(
                    () -> post("/v4/game_time_to_beats", body, TimeToBeatResponse[].class));
            if (rows.isEmpty() || rows.get(0).normally() == null || rows.get(0).normally() <= 0) {
                return null;
            }
            return Math.round(rows.get(0).normally() / 3600.0f);
        } catch (RuntimeException e) {
            // Best-effort: a missing figure or a transient error just means the
            // pick fills in without a time-to-beat, never that it fails.
            return null;
        }
    }

    /**
     * Runs an IGDB call, spending exactly one token refresh on a 401 (a token
     * revoked before its expiry) before giving up — a second 401 means the
     * credentials themselves are wrong, so retrying would just loop.
     */
    private <T> List<T> withRetry(java.util.function.Supplier<T[]> call) {
        try {
            return toList(call.get());
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() != 401) {
                throw e;
            }
            tokens.invalidate();
            return toList(call.get());
        }
    }

    private static <T> List<T> toList(T[] response) {
        if (response == null) {
            throw new UpstreamException("IGDB returned an unexpected response", null);
        }
        return List.of(response);
    }

    private <T> T[] post(String path, String body, Class<T[]> responseType) {
        return client.post()
                .uri(path)
                .header("Client-ID", tokens.clientId())
                .header("Authorization", "Bearer " + tokens.token())
                .contentType(MediaType.TEXT_PLAIN)
                .body(body)
                .retrieve()
                .body(responseType);
    }

    /**
     * Builds the Apicalypse query. The search term is interpolated into a
     * quoted string, so quotes and backslashes are escaped first — otherwise a
     * title containing a quote would end the string early and produce a syntax
     * error at best. Newlines go too: the language is statement-per-line.
     */
    static String apicalypse(String query) {
        String trimmed = query.length() > MAX_QUERY_LENGTH
                ? query.substring(0, MAX_QUERY_LENGTH)
                : query;
        String escaped = trimmed
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replaceAll("[\\r\\n]", " ");
        return "search \"" + escaped + "\"; " + GAME_FIELDS + "limit " + SEARCH_LIMIT + ";";
    }

    private static IgdbGame toGame(IgdbGameResponse raw) {
        List<String> slugs = raw.platforms() == null
                ? List.of()
                : raw.platforms().stream()
                        .map(IgdbGameResponse.Platform::slug)
                        .filter(s -> s != null && !s.isBlank())
                        .toList();
        return new IgdbGame(
                raw.id(),
                raw.name(),
                releaseDate(raw.firstReleaseDate()),
                raw.cover() == null ? null : raw.cover().imageId(),
                slugs,
                raw.aggregatedRating(),
                developer(raw));
    }

    /** The first company credited as a developer; publishers are ignored. */
    private static String developer(IgdbGameResponse raw) {
        if (raw.involvedCompanies() == null) {
            return null;
        }
        return raw.involvedCompanies().stream()
                .filter(c -> Boolean.TRUE.equals(c.developer()) && c.company() != null)
                .map(c -> c.company().name())
                .filter(n -> n != null && !n.isBlank())
                .findFirst()
                .orElse(null);
    }

    /** IGDB dates are Unix seconds, and are absent for unannounced titles. */
    private static LocalDate releaseDate(Long epochSeconds) {
        return epochSeconds == null
                ? null
                : Instant.ofEpochSecond(epochSeconds).atZone(ZoneOffset.UTC).toLocalDate();
    }

    /**
     * A search hit with its raw IGDB platform slugs still attached; the service
     * turns those into one of our platform codes, since that mapping lives in
     * the {@code game_platform} table and the client owns no repository.
     */
    public record IgdbGame(
            Integer id, String name, LocalDate releasedAt, String coverImageId,
            List<String> platformSlugs, Double aggregatedRating, String developer) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record IgdbGameResponse(
            Integer id,
            String name,
            @JsonProperty("first_release_date") Long firstReleaseDate,
            Cover cover,
            List<Platform> platforms,
            @JsonProperty("aggregated_rating") Double aggregatedRating,
            @JsonProperty("involved_companies") List<InvolvedCompany> involvedCompanies) {

        @JsonIgnoreProperties(ignoreUnknown = true)
        record Cover(@JsonProperty("image_id") String imageId) {}

        @JsonIgnoreProperties(ignoreUnknown = true)
        record Platform(String slug) {}

        @JsonIgnoreProperties(ignoreUnknown = true)
        record InvolvedCompany(Company company, Boolean developer) {

            @JsonIgnoreProperties(ignoreUnknown = true)
            record Company(String name) {}
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TimeToBeatResponse(Integer normally) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PopularityResponse(@JsonProperty("game_id") Integer gameId) {}
}
