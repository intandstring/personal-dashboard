package com.dashboard.modules.games;

import com.dashboard.core.error.UpstreamException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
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

    private final RestClient client;
    private final IgdbTokenProvider tokens;

    public IgdbClient(@Value("${igdb.base-url:https://api.igdb.com}") String baseUrl,
                      IgdbTokenProvider tokens) {
        this.client = RestClient.builder().baseUrl(baseUrl).build();
        this.tokens = tokens;
    }

    public boolean isConfigured() {
        return tokens.isConfigured();
    }

    public List<IgdbGame> search(String query) {
        tokens.requireConfigured();
        String body = apicalypse(query);
        try {
            return withRetry(() -> post("/v4/games", body, IgdbGameResponse[].class))
                    .stream().map(IgdbClient::toGame).toList();
        } catch (RestClientException e) {
            throw new UpstreamException("Game search is unavailable", e);
        }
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
        return "search \"" + escaped + "\"; "
                + "fields name,first_release_date,cover.image_id,platforms.slug,"
                + "aggregated_rating,involved_companies.company.name,involved_companies.developer; "
                + "limit " + SEARCH_LIMIT + ";";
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
}
