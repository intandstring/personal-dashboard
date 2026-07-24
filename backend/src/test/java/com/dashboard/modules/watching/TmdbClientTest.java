package com.dashboard.modules.watching;

import static org.assertj.core.api.Assertions.assertThat;

import com.dashboard.testsupport.StubHttpServer;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Exercises the real JSON→DTO mapping against a stub server, rather than through
 * a mock of the client: the parsing (people filtered out, specials dropped, a
 * region's providers picked, a zero score treated as "unrated") is the logic
 * worth pinning down.
 */
class TmdbClientTest {

    private static TmdbClient clientFor(StubHttpServer server) {
        return new TmdbClient(server.baseUrl(), "key");
    }

    @Test
    void searchFlattensTitlesDropsPeopleAndReadsVoteAverage() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue("/3/search/multi", 200, """
                    {"results":[
                      {"id":603,"media_type":"movie","title":"The Matrix",
                       "release_date":"1999-03-31","vote_average":8.2},
                      {"id":95396,"media_type":"tv","name":"Severance",
                       "first_air_date":"2022-02-18","vote_average":0.0},
                      {"id":6384,"media_type":"person","name":"Keanu Reeves"}]}
                    """);

            List<MediaSearchResultDto> results = clientFor(server).search("matrix");

            assertThat(results).hasSize(2);
            MediaSearchResultDto movie = results.get(0);
            assertThat(movie.mediaType()).isEqualTo(WatchItem.MOVIE);
            assertThat(movie.title()).isEqualTo("The Matrix");
            assertThat(movie.releaseYear()).isEqualTo(1999);
            assertThat(movie.voteAverage()).isEqualTo(8.2);
            // A zero score means "no votes yet", not an actual rating of 0.
            assertThat(results.get(1).voteAverage()).isNull();
        }
    }

    @Test
    void seriesInfoDropsSpecialsAndKeepsPerSeasonCounts() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue("/3/tv/95396", 200, """
                    {"number_of_seasons":2,"seasons":[
                      {"season_number":0,"episode_count":5},
                      {"season_number":1,"episode_count":9},
                      {"season_number":2,"episode_count":10}]}
                    """);

            TmdbClient.SeriesInfo info = clientFor(server).seriesInfo(95396);

            assertThat(info.totalSeasons()).isEqualTo(2);
            // Season 0 (specials) is excluded from the run.
            assertThat(info.episodeCounts()).containsOnly(
                    org.assertj.core.api.Assertions.entry(1, 9),
                    org.assertj.core.api.Assertions.entry(2, 10));
        }
    }

    @Test
    void trendingFlattensAndDropsPeople() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue("/3/trending/all/week", 200, """
                    {"results":[
                      {"id":1,"media_type":"movie","title":"Dune","release_date":"2021-10-22"},
                      {"id":2,"media_type":"person","name":"Someone"}]}
                    """);

            List<MediaSearchResultDto> results = clientFor(server).trending(null, 1);

            assertThat(results).hasSize(1);
            assertThat(results.get(0).title()).isEqualTo("Dune");
        }
    }

    /**
     * Auto-finishing "+1 episode" hangs off this flag, so the mapping from
     * TMDB's vocabulary has to be right: a returning series must never read as
     * ended, or a show still airing would be filed away on its latest episode.
     */
    @Test
    void seriesInfoReadsWhetherTheShowHasEnded() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue("/3/tv/1396", 200, """
                    {"number_of_seasons":5,"status":"Ended",
                     "seasons":[{"season_number":1,"episode_count":7}]}
                    """);

            assertThat(clientFor(server).seriesInfo(1396).seriesEnded()).isTrue();
        }
    }

    @Test
    void aReturningSeriesIsNotEnded() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue("/3/tv/95396", 200, """
                    {"number_of_seasons":3,"status":"Returning Series","seasons":[]}
                    """);

            assertThat(clientFor(server).seriesInfo(95396).seriesEnded()).isFalse();
        }
    }

    /** No status at all stays unknown — distinct from "still running". */
    @Test
    void anAbsentStatusLeavesEndedUnknown() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue("/3/tv/7", 200, "{\"number_of_seasons\":1,\"seasons\":[]}");

            assertThat(clientFor(server).seriesInfo(7).seriesEnded()).isNull();
        }
    }

    /**
     * The top-rated lists carry no media_type at all, unlike trending — the
     * type has to come from the endpoint that was called, or every row would
     * be dropped as if it were a person.
     */
    @Test
    void topRatedSuppliesTheMediaTypeTheRowsOmit() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue("/3/tv/top_rated", 200, """
                    {"results":[{"id":1396,"name":"Breaking Bad",
                                 "first_air_date":"2008-01-20","vote_average":8.9}]}
                    """);

            List<MediaSearchResultDto> results = clientFor(server).topRated(WatchItem.TV, 1);

            assertThat(results).hasSize(1);
            assertThat(results.get(0).mediaType()).isEqualTo(WatchItem.TV);
            assertThat(results.get(0).title()).isEqualTo("Breaking Bad");
            assertThat(results.get(0).releaseYear()).isEqualTo(2008);
        }
    }

    @Test
    void trendingNarrowsToOneMediaTypeAndPages() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue("/3/trending/tv/week", 200, "{\"results\":[]}");

            clientFor(server).trending(WatchItem.TV, 3);

            StubHttpServer.Received request = server.receivedFor("/3/trending/tv/week").get(0);
            assertThat(request.path()).isEqualTo("/3/trending/tv/week");
            assertThat(request.query()).contains("page=3");
        }
    }

    @Test
    void watchProvidersReadsFlatrateForTheGivenRegion() throws IOException {
        try (StubHttpServer server = new StubHttpServer()) {
            server.enqueue("/3/movie/603/watch/providers", 200, """
                    {"results":{"US":{"flatrate":[
                      {"provider_name":"Netflix","logo_path":"/n.jpg"}]}}}
                    """);

            assertThat(clientFor(server).watchProviders(WatchItem.MOVIE, 603, "US"))
                    .containsExactly(new WatchProviderDto("Netflix", "/n.jpg"));
            // A region TMDB has no data for is simply empty, not an error.
            assertThat(clientFor(server).watchProviders(WatchItem.MOVIE, 603, "ZZ")).isEmpty();
        }
    }
}
