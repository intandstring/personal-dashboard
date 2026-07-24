package com.dashboard.modules.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.dashboard.core.error.BadRequestException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * The discovery feeds are the one place the games module talks to IGDB without
 * a user action behind each call, so the cache is what keeps a dashboard left
 * open all day inside IGDB's 4 requests/second free tier.
 */
class GameServiceTest {

    private GameRepository repository;
    private GamePlatformRepository platformRepository;
    private GameStatusRepository statusRepository;
    private IgdbClient igdb;
    private MutableClock clock;
    private GameService service;

    /** A clock the test moves by hand, so cache expiry needs no sleeping. */
    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-07-24T10:00:00Z");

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

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(GameRepository.class);
        platformRepository = Mockito.mock(GamePlatformRepository.class);
        statusRepository = Mockito.mock(GameStatusRepository.class);
        igdb = Mockito.mock(IgdbClient.class);
        clock = new MutableClock();
        service = new GameService(repository, platformRepository, statusRepository, igdb, clock);
        when(platformRepository.findAllByOrderBySortOrderAsc()).thenReturn(List.of());
    }

    private static IgdbClient.IgdbGame game(int id, String name) {
        return new IgdbClient.IgdbGame(
                id, name, LocalDate.of(2027, 3, 1), "co1", List.of(), 88.0, "Team Cherry");
    }

    @Test
    void rejectsAnUnknownFeed() {
        assertThatThrownBy(() -> service.discover("NONSENSE"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unknown game feed");
        verifyNoInteractions(igdb);
    }

    @Test
    void mapsAFeedThroughTheSearchResultShape() {
        when(igdb.upcoming()).thenReturn(List.of(game(1, "Silksong")));

        List<GameSearchResultDto> results = service.discover(GameFeed.UPCOMING);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).name()).isEqualTo("Silksong");
        assertThat(results.get(0).igdbRating()).isEqualTo(88.0);
        assertThat(results.get(0).developer()).isEqualTo("Team Cherry");
    }

    @Test
    void repeatedFeedIsServedFromCache() {
        when(igdb.upcoming()).thenReturn(List.of(game(1, "Silksong")));

        service.discover(GameFeed.UPCOMING);
        service.discover(GameFeed.UPCOMING);

        verify(igdb, times(1)).upcoming();
    }

    /** One feed's cache must never answer another's question. */
    @Test
    void feedsAreCachedSeparately() {
        when(igdb.upcoming()).thenReturn(List.of(game(1, "Silksong")));
        when(igdb.topRated()).thenReturn(List.of(game(2, "Balatro")));

        assertThat(service.discover(GameFeed.UPCOMING).get(0).name()).isEqualTo("Silksong");
        assertThat(service.discover(GameFeed.TOP_RATED).get(0).name()).isEqualTo("Balatro");

        verify(igdb, times(1)).upcoming();
        verify(igdb, times(1)).topRated();
    }

    @Test
    void cachedFeedExpires() {
        when(igdb.popular()).thenReturn(List.of());

        service.discover(GameFeed.POPULAR);
        clock.advance(Duration.ofHours(7));
        service.discover(GameFeed.POPULAR);

        verify(igdb, times(2)).popular();
    }
}
