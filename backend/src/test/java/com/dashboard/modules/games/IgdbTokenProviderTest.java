package com.dashboard.modules.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dashboard.core.error.NotConfiguredException;
import com.dashboard.core.error.UpstreamException;
import com.dashboard.testsupport.StubHttpServer;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/**
 * The token cache is the whole point of this class: a Twitch app token lasts
 * ~60 days, so it must be reused across calls and refreshed before it lapses on
 * a deployment that stays up for months.
 */
class IgdbTokenProviderTest {

    private static final String TOKEN_PATH = "/oauth2/token";

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-07-22T10:00:00Z");

        void advance(Duration by) {
            now = now.plus(by);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    @Test
    void fetchesOnceAndReusesTheToken() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 200, "{\"access_token\":\"abc\",\"expires_in\":5184000}");
            IgdbTokenProvider tokens = new IgdbTokenProvider(
                    server.baseUrl(), "id", "secret", new MutableClock());

            assertThat(tokens.token()).isEqualTo("abc");
            assertThat(tokens.token()).isEqualTo("abc");

            assertThat(server.receivedFor(TOKEN_PATH)).hasSize(1);
        }
    }

    @Test
    void refreshesWhenTheTokenIsAboutToExpire() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            // Two-minute token: shorter than the five-minute refresh margin, so
            // the second call must go back to Twitch.
            server.enqueue(TOKEN_PATH, 200, "{\"access_token\":\"first\",\"expires_in\":120}");
            server.enqueue(TOKEN_PATH, 200, "{\"access_token\":\"second\",\"expires_in\":5184000}");
            MutableClock clock = new MutableClock();
            IgdbTokenProvider tokens =
                    new IgdbTokenProvider(server.baseUrl(), "id", "secret", clock);

            assertThat(tokens.token()).isEqualTo("first");
            clock.advance(Duration.ofSeconds(30));
            assertThat(tokens.token()).isEqualTo("second");

            assertThat(server.receivedFor(TOKEN_PATH)).hasSize(2);
        }
    }

    @Test
    void invalidateForcesAFreshFetch() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 200, "{\"access_token\":\"first\",\"expires_in\":5184000}");
            server.enqueue(TOKEN_PATH, 200, "{\"access_token\":\"second\",\"expires_in\":5184000}");
            IgdbTokenProvider tokens = new IgdbTokenProvider(
                    server.baseUrl(), "id", "secret", new MutableClock());

            assertThat(tokens.token()).isEqualTo("first");
            tokens.invalidate();
            assertThat(tokens.token()).isEqualTo("second");
        }
    }

    /** Missing credentials never reach the network — that would just be slow. */
    @Test
    void missingCredentialsAreNotConfiguredRatherThanAFailure() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            IgdbTokenProvider tokens =
                    new IgdbTokenProvider(server.baseUrl(), "", "", new MutableClock());

            assertThat(tokens.isConfigured()).isFalse();
            assertThatThrownBy(tokens::token)
                    .isInstanceOf(NotConfiguredException.class)
                    .hasMessageContaining("IGDB_CLIENT_ID");
            assertThat(server.received()).isEmpty();
        }
    }

    /** Blank-but-present values count as missing, not as a credential to try. */
    @Test
    void whitespaceCredentialsCountAsMissing() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            assertThat(new IgdbTokenProvider(server.baseUrl(), "  ", "secret", new MutableClock())
                    .isConfigured()).isFalse();
        }
    }

    @Test
    void aFailingTokenEndpointBecomesAnUpstreamFailure() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 500, "{}");
            IgdbTokenProvider tokens = new IgdbTokenProvider(
                    server.baseUrl(), "id", "secret", new MutableClock());

            assertThatThrownBy(tokens::token)
                    .isInstanceOf(UpstreamException.class)
                    // The message must not leak the credentials it was using.
                    .hasMessage("Could not authenticate with IGDB");
        }
    }
}
