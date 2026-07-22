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
            return post(body);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() != 401) {
                throw new UpstreamException("Game search is unavailable", e);
            }
            // The token was rejected before its expiry — revoked, or invalidated
            // on Twitch's side. Drop it and try once with a fresh one; a second
            // 401 means the credentials themselves are wrong, so stop there.
            tokens.invalidate();
            try {
                return post(body);
            } catch (RestClientException retry) {
                throw new UpstreamException("Game search is unavailable", retry);
            }
        } catch (RestClientException e) {
            throw new UpstreamException("Game search is unavailable", e);
        }
    }

    private List<IgdbGame> post(String body) {
        IgdbGameResponse[] response = client.post()
                .uri("/v4/games")
                .header("Client-ID", tokens.clientId())
                .header("Authorization", "Bearer " + tokens.token())
                .contentType(MediaType.TEXT_PLAIN)
                .body(body)
                .retrieve()
                .body(IgdbGameResponse[].class);
        if (response == null) {
            throw new UpstreamException("Game search returned an unexpected response", null);
        }
        return List.of(response).stream().map(IgdbClient::toGame).toList();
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
                + "fields name,first_release_date,cover.image_id,platforms.slug; "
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
                slugs);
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
            Integer id, String name, LocalDate releasedAt,
            String coverImageId, List<String> platformSlugs) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record IgdbGameResponse(
            Integer id,
            String name,
            @JsonProperty("first_release_date") Long firstReleaseDate,
            Cover cover,
            List<Platform> platforms) {

        @JsonIgnoreProperties(ignoreUnknown = true)
        record Cover(@JsonProperty("image_id") String imageId) {}

        @JsonIgnoreProperties(ignoreUnknown = true)
        record Platform(String slug) {}
    }
}
