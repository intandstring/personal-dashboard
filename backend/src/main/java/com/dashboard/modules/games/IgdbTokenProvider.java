package com.dashboard.modules.games;

import com.dashboard.core.error.NotConfiguredException;
import com.dashboard.core.error.UpstreamException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * IGDB authenticates through Twitch, so every call needs a bearer token from
 * the client-credentials grant. Twitch app tokens last about 60 days, which is
 * the whole reason this class exists: fetching one per request would be absurd,
 * and fetching one at startup would eventually expire under a deployment that
 * stays up for months (which is exactly what the Pi is for).
 *
 * <p>So the token is fetched lazily, cached, and refreshed once it comes within
 * {@link #REFRESH_MARGIN} of expiry. The client secret is only ever sent to
 * Twitch and never appears in a response or a log line.
 */
@Component
public class IgdbTokenProvider {

    /** Refresh this far ahead of expiry, so a call never races the deadline. */
    private static final Duration REFRESH_MARGIN = Duration.ofMinutes(5);

    private final RestClient client;
    private final String clientId;
    private final String clientSecret;
    private final Clock clock;
    private final AtomicReference<CachedToken> cached = new AtomicReference<>();

    @Autowired
    public IgdbTokenProvider(@Value("${igdb.token-url:https://id.twitch.tv}") String tokenUrl,
                             @Value("${igdb.client-id:}") String clientId,
                             @Value("${igdb.client-secret:}") String clientSecret) {
        this(tokenUrl, clientId, clientSecret, Clock.systemUTC());
    }

    IgdbTokenProvider(String tokenUrl, String clientId, String clientSecret, Clock clock) {
        this.client = RestClient.builder().baseUrl(tokenUrl).build();
        this.clientId = clientId == null ? "" : clientId.trim();
        this.clientSecret = clientSecret == null ? "" : clientSecret.trim();
        this.clock = clock;
    }

    public boolean isConfigured() {
        return !clientId.isEmpty() && !clientSecret.isEmpty();
    }

    public String clientId() {
        return clientId;
    }

    public void requireConfigured() {
        if (!isConfigured()) {
            throw new NotConfiguredException("Game search needs IGDB credentials — set "
                    + "IGDB_CLIENT_ID and IGDB_CLIENT_SECRET (see DEPLOY.md)");
        }
    }

    /** A valid token, fetching or refreshing only when the cached one is spent. */
    public String token() {
        requireConfigured();
        CachedToken current = cached.get();
        Instant now = clock.instant();
        if (current != null && current.expiresAt().minus(REFRESH_MARGIN).isAfter(now)) {
            return current.value();
        }
        return fetch();
    }

    /**
     * Discards the cached token so the next {@link #token()} fetches a fresh
     * one. Called when IGDB rejects a token that had not yet expired — revoked
     * credentials, or a token invalidated on Twitch's side.
     */
    public void invalidate() {
        cached.set(null);
    }

    private String fetch() {
        TokenResponse response;
        try {
            response = client.post()
                    .uri(uri -> uri.path("/oauth2/token")
                            .queryParam("client_id", clientId)
                            .queryParam("client_secret", clientSecret)
                            .queryParam("grant_type", "client_credentials")
                            .build())
                    .retrieve()
                    .body(TokenResponse.class);
        } catch (RestClientException e) {
            // The message deliberately says nothing about the credentials.
            throw new UpstreamException("Could not authenticate with IGDB", e);
        }
        if (response == null || response.accessToken() == null || response.accessToken().isBlank()) {
            throw new UpstreamException("IGDB returned an unexpected token response", null);
        }
        long expiresIn = response.expiresIn() == null ? 3600L : response.expiresIn();
        cached.set(new CachedToken(
                response.accessToken(), clock.instant().plusSeconds(expiresIn)));
        return response.accessToken();
    }

    private record CachedToken(String value, Instant expiresAt) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("expires_in") Long expiresIn) {}
}
