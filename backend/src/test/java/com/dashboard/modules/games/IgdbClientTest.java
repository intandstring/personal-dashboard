package com.dashboard.modules.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dashboard.core.error.UpstreamException;
import com.dashboard.testsupport.StubHttpServer;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class IgdbClientTest {

    private static final String TOKEN_PATH = "/oauth2/token";
    private static final String GAMES_PATH = "/v4/games";
    private static final String TIME_TO_BEAT_PATH = "/v4/game_time_to_beats";
    private static final String TOKEN_OK = "{\"access_token\":\"abc\",\"expires_in\":5184000}";

    private static IgdbClient clientFor(StubHttpServer server) {
        return new IgdbClient(server.baseUrl(), new IgdbTokenProvider(
                server.baseUrl(), "id", "secret", Clock.systemUTC()));
    }

    /**
     * The search term is interpolated into a quoted Apicalypse string, so a
     * title containing a quote would otherwise close the string early and turn
     * the rest of the query into a syntax error.
     */
    @Test
    void escapesQuotesAndBackslashesInTheQuery() {
        String query = IgdbClient.apicalypse("say \"hello\" \\ now");

        assertThat(query).contains("search \"say \\\"hello\\\" \\\\ now\";");
    }

    @Test
    void flattensNewlinesInTheQuery() {
        assertThat(IgdbClient.apicalypse("one\ntwo")).contains("search \"one two\";");
    }

    @Test
    void capsQueryLength() {
        String long_ = "x".repeat(500);

        // 100-character cap, and the query is still syntactically complete.
        assertThat(IgdbClient.apicalypse(long_)).contains("search \"" + "x".repeat(100) + "\";");
    }

    @Test
    void mapsResultsIncludingUnixReleaseDates() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 200, TOKEN_OK);
            // 1487894400 = 2017-02-24T00:00:00Z
            server.enqueue(GAMES_PATH, 200, """
                    [{"id":1905,"name":"Hollow Knight","first_release_date":1487894400,
                      "cover":{"image_id":"co1rgi"},
                      "platforms":[{"slug":"win"},{"slug":"switch"}]}]
                    """);

            List<IgdbClient.IgdbGame> games = clientFor(server).search("hollow knight");

            assertThat(games).hasSize(1);
            IgdbClient.IgdbGame game = games.get(0);
            assertThat(game.id()).isEqualTo(1905);
            assertThat(game.name()).isEqualTo("Hollow Knight");
            assertThat(game.releasedAt()).isEqualTo(LocalDate.of(2017, 2, 24));
            assertThat(game.coverImageId()).isEqualTo("co1rgi");
            assertThat(game.platformSlugs()).containsExactly("win", "switch");
        }
    }

    @Test
    void mapsRatingAndFirstDeveloper() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 200, TOKEN_OK);
            // Two involved companies; only the one flagged developer counts, and
            // the publisher is ignored.
            server.enqueue(GAMES_PATH, 200, """
                    [{"id":1905,"name":"Hollow Knight","aggregated_rating":88.5,
                      "involved_companies":[
                        {"company":{"name":"Team Cherry"},"developer":true},
                        {"company":{"name":"A Publisher"},"developer":false}]}]
                    """);

            IgdbClient.IgdbGame game = clientFor(server).search("hollow").get(0);

            assertThat(game.aggregatedRating()).isEqualTo(88.5);
            assertThat(game.developer()).isEqualTo("Team Cherry");
        }
    }

    @Test
    void timeToBeatConvertsSecondsToWholeHours() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 200, TOKEN_OK);
            // 97200s = 27h exactly.
            server.enqueue(TIME_TO_BEAT_PATH, 200, "[{\"normally\":97200}]");

            assertThat(clientFor(server).timeToBeat(1905)).isEqualTo(27);
        }
    }

    /** No figure is normal for many games — best-effort means null, not a throw. */
    @Test
    void timeToBeatIsNullWhenIgdbHasNoFigure() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 200, TOKEN_OK);
            server.enqueue(TIME_TO_BEAT_PATH, 200, "[]");

            assertThat(clientFor(server).timeToBeat(1905)).isNull();
        }
    }

    /** A time-to-beat lookup that errors must not break the pick — just null. */
    @Test
    void timeToBeatSwallowsUpstreamErrors() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 200, TOKEN_OK);
            server.enqueue(TIME_TO_BEAT_PATH, 500, "{}");

            assertThat(clientFor(server).timeToBeat(1905)).isNull();
        }
    }

    /** An unannounced game has no release date, and no cover to show. */
    @Test
    void toleratesMissingDateCoverAndPlatforms() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 200, TOKEN_OK);
            server.enqueue(GAMES_PATH, 200, "[{\"id\":7,\"name\":\"Untitled\"}]");

            IgdbClient.IgdbGame game = clientFor(server).search("untitled").get(0);

            assertThat(game.releasedAt()).isNull();
            assertThat(game.coverImageId()).isNull();
            assertThat(game.platformSlugs()).isEmpty();
        }
    }

    @Test
    void sendsCredentialsAndAnApicalypseBody() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 200, TOKEN_OK);
            server.enqueue(GAMES_PATH, 200, "[]");

            clientFor(server).search("hades");

            StubHttpServer.Received request = server.receivedFor(GAMES_PATH).get(0);
            assertThat(request.method()).isEqualTo("POST");
            assertThat(request.clientId()).isEqualTo("id");
            assertThat(request.authorization()).isEqualTo("Bearer abc");
            assertThat(request.body()).startsWith("search \"hades\";");
            assertThat(request.body()).contains("cover.image_id");
        }
    }

    /**
     * A token can be revoked before it expires, so one 401 buys a refresh and a
     * retry — but only one, or wrong credentials would loop.
     */
    @Test
    void retriesOnceAfterA401() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 200, "{\"access_token\":\"stale\",\"expires_in\":5184000}");
            server.enqueue(TOKEN_PATH, 200, "{\"access_token\":\"fresh\",\"expires_in\":5184000}");
            server.enqueue(GAMES_PATH, 401, "{}");
            server.enqueue(GAMES_PATH, 200, "[{\"id\":1,\"name\":\"Hades\"}]");

            List<IgdbClient.IgdbGame> games = clientFor(server).search("hades");

            assertThat(games).hasSize(1);
            List<StubHttpServer.Received> calls = server.receivedFor(GAMES_PATH);
            assertThat(calls).hasSize(2);
            assertThat(calls.get(0).authorization()).isEqualTo("Bearer stale");
            assertThat(calls.get(1).authorization()).isEqualTo("Bearer fresh");
        }
    }

    @Test
    void aSecondUnauthorizedGivesUp() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 200, TOKEN_OK);
            server.enqueue(GAMES_PATH, 401, "{}");

            assertThatThrownBy(() -> clientFor(server).search("hades"))
                    .isInstanceOf(UpstreamException.class);
            assertThat(server.receivedFor(GAMES_PATH)).hasSize(2);
        }
    }

    @Test
    void anUpstreamErrorBecomesAnUpstreamFailure() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue(TOKEN_PATH, 200, TOKEN_OK);
            server.enqueue(GAMES_PATH, 500, "{}");

            assertThatThrownBy(() -> clientFor(server).search("hades"))
                    .isInstanceOf(UpstreamException.class)
                    .hasMessage("Game search is unavailable");
        }
    }
}
