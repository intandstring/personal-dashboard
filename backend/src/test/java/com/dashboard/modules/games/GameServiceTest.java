package com.dashboard.modules.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.page.PageDto;
import java.lang.reflect.Field;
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

    /** Lookup rows have no public constructor; the tests need one anyway. */
    private static GamePlatform platform(String code, String igdbSlug) {
        try {
            GamePlatform platform = new GamePlatform();
            setField(platform, "code", code);
            setField(platform, "igdbSlug", igdbSlug);
            return platform;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void setField(Object target, String name, Object value)
            throws ReflectiveOperationException {
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException e) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    @Test
    void rejectsAnUnknownFeed() {
        assertThatThrownBy(() -> service.discover("NONSENSE", List.of(), 1))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unknown game feed");
        verifyNoInteractions(igdb);
    }

    @Test
    void mapsAFeedThroughTheSearchResultShape() {
        when(igdb.upcoming(List.of())).thenReturn(List.of(game(1, "Silksong")));

        List<GameSearchResultDto> results =
                service.discover(GameFeed.UPCOMING, List.of(), 1).results();

        assertThat(results).hasSize(1);
        assertThat(results.get(0).name()).isEqualTo("Silksong");
        assertThat(results.get(0).igdbRating()).isEqualTo(88.0);
        assertThat(results.get(0).developer()).isEqualTo("Team Cherry");
    }

    @Test
    void repeatedFeedIsServedFromCache() {
        when(igdb.upcoming(List.of())).thenReturn(List.of(game(1, "Silksong")));

        service.discover(GameFeed.UPCOMING, List.of(), 1);
        service.discover(GameFeed.UPCOMING, List.of(), 1);

        verify(igdb, times(1)).upcoming(List.of());
    }

    /** One feed's cache must never answer another's question. */
    @Test
    void feedsAreCachedSeparately() {
        when(igdb.upcoming(List.of())).thenReturn(List.of(game(1, "Silksong")));
        when(igdb.topRated(List.of())).thenReturn(List.of(game(2, "Balatro")));

        assertThat(service.discover(GameFeed.UPCOMING, List.of(), 1).results().get(0).name()).isEqualTo("Silksong");
        assertThat(service.discover(GameFeed.TOP_RATED, List.of(), 1).results().get(0).name()).isEqualTo("Balatro");

        verify(igdb, times(1)).upcoming(List.of());
        verify(igdb, times(1)).topRated(List.of());
    }

    /**
     * The chips send our platform codes; IGDB only understands its own slugs,
     * and the translation is the same game_platform.igdb_slug mapping search
     * uses — so the filter and the search pre-selection can never disagree.
     */
    @Test
    void translatesPlatformCodesToIgdbSlugs() {
        when(platformRepository.findAllByOrderBySortOrderAsc())
                .thenReturn(List.of(platform("PC", "win"), platform("SWITCH_2", "switch-2")));
        when(igdb.upcoming(List.of("switch-2"))).thenReturn(List.of(game(1, "Silksong")));

        List<GameSearchResultDto> results =
                service.discover(GameFeed.UPCOMING, List.of("SWITCH_2"), 1).results();

        assertThat(results).hasSize(1);
        verify(igdb).upcoming(List.of("switch-2"));
    }

    /**
     * A game on both PC and a console, found while filtering to the console,
     * must resolve to the console — PC sorts first, so the naive "first match
     * in display order" would file it under exactly the platform the user
     * filtered out, and Add would save it that way.
     */
    @Test
    void resolvesPlatformAgainstTheFilterNotJustSortOrder() {
        when(platformRepository.findAllByOrderBySortOrderAsc())
                .thenReturn(List.of(platform("PC", "win"), platform("SWITCH_2", "switch-2")));
        IgdbClient.IgdbGame multi = new IgdbClient.IgdbGame(
                1, "Multiplatform", LocalDate.of(2027, 1, 1), "co1",
                List.of("win", "switch-2"), null, null);
        when(igdb.upcoming(List.of("switch-2"))).thenReturn(List.of(multi));

        List<GameSearchResultDto> filtered =
                service.discover(GameFeed.UPCOMING, List.of("SWITCH_2"), 1).results();

        assertThat(filtered.get(0).platformCode()).isEqualTo("SWITCH_2");
    }

    /** With no filter it still falls back to display order, as search does. */
    @Test
    void resolvesPlatformBySortOrderWhenUnfiltered() {
        when(platformRepository.findAllByOrderBySortOrderAsc())
                .thenReturn(List.of(platform("PC", "win"), platform("SWITCH_2", "switch-2")));
        IgdbClient.IgdbGame multi = new IgdbClient.IgdbGame(
                1, "Multiplatform", LocalDate.of(2027, 1, 1), "co1",
                List.of("win", "switch-2"), null, null);
        when(igdb.upcoming(List.of())).thenReturn(List.of(multi));

        assertThat(service.discover(GameFeed.UPCOMING, List.of(), 1).results().get(0).platformCode())
                .isEqualTo("PC");
    }

    /** A platform with no slug mapped simply cannot be filtered on. */
    @Test
    void skipsPlatformsWithNoSlugMapped() {
        when(platformRepository.findAllByOrderBySortOrderAsc())
                .thenReturn(List.of(platform("RETRO", null), platform("PS5", "ps5")));
        when(igdb.topRated(List.of("ps5"))).thenReturn(List.of());

        service.discover(GameFeed.TOP_RATED, List.of("RETRO", "PS5"), 1);

        verify(igdb).topRated(List.of("ps5"));
    }

    @Test
    void rejectsAnUnknownPlatform() {
        when(platformRepository.findAllByOrderBySortOrderAsc())
                .thenReturn(List.of(platform("PS5", "ps5")));

        assertThatThrownBy(() -> service.discover(GameFeed.UPCOMING, List.of("DREAMCAST"), 1))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unknown game platform");
        verifyNoInteractions(igdb);
    }

    /** The selection is part of the question, so it must be part of the key. */
    @Test
    void differentPlatformSelectionsAreCachedSeparately() {
        when(platformRepository.findAllByOrderBySortOrderAsc())
                .thenReturn(List.of(platform("PC", "win"), platform("PS5", "ps5")));
        when(igdb.upcoming(List.of("win"))).thenReturn(List.of(game(1, "A PC Game")));
        when(igdb.upcoming(List.of("ps5"))).thenReturn(List.of(game(2, "A PS5 Game")));

        assertThat(service.discover(GameFeed.UPCOMING, List.of("PC"), 1).results().get(0).name())
                .isEqualTo("A PC Game");
        assertThat(service.discover(GameFeed.UPCOMING, List.of("PS5"), 1).results().get(0).name())
                .isEqualTo("A PS5 Game");
    }

    /** Order of the chips clicked must not split the cache entry. */
    @Test
    void platformSelectionOrderDoesNotAffectTheCacheKey() {
        when(platformRepository.findAllByOrderBySortOrderAsc())
                .thenReturn(List.of(platform("PC", "win"), platform("PS5", "ps5")));
        when(igdb.upcoming(List.of("win", "ps5"))).thenReturn(List.of(game(1, "Both")));

        service.discover(GameFeed.UPCOMING, List.of("PC", "PS5"), 1);
        service.discover(GameFeed.UPCOMING, List.of("PS5", "PC"), 1);

        verify(igdb, times(1)).upcoming(List.of("win", "ps5"));
    }

    /**
     * One upstream fetch covers every page, so paging is a slice — and the page
     * count reflects what actually came back rather than always offering five.
     */
    @Test
    void pagesSliceASingleUpstreamFetch() {
        List<IgdbClient.IgdbGame> pool = new java.util.ArrayList<>();
        for (int i = 1; i <= 30; i++) {
            pool.add(game(i, "G" + i));
        }
        when(igdb.upcoming(List.of())).thenReturn(List.copyOf(pool));

        PageDto<GameSearchResultDto> first = service.discover(GameFeed.UPCOMING, List.of(), 1);
        PageDto<GameSearchResultDto> third = service.discover(GameFeed.UPCOMING, List.of(), 3);

        assertThat(first.results()).hasSize(12);
        assertThat(first.results().get(0).name()).isEqualTo("G1");
        // 30 results over pages of 12 is three pages, the last a partial one.
        assertThat(first.totalPages()).isEqualTo(3);
        assertThat(third.page()).isEqualTo(3);
        assertThat(third.results()).hasSize(6);
        assertThat(third.results().get(0).name()).isEqualTo("G25");

        // Still only one upstream call for all of it.
        verify(igdb, times(1)).upcoming(List.of());
    }

    /** A page past the end lands on the last real page, not an empty grid. */
    @Test
    void clampsPagesBeyondTheResultSet() {
        when(igdb.upcoming(List.of())).thenReturn(List.of(game(1, "Only one")));

        PageDto<GameSearchResultDto> page = service.discover(GameFeed.UPCOMING, List.of(), 5);

        assertThat(page.page()).isEqualTo(1);
        assertThat(page.totalPages()).isEqualTo(1);
        assertThat(page.results()).hasSize(1);
    }

    @Test
    void cachedFeedExpires() {
        when(igdb.popular(List.of())).thenReturn(List.of());

        service.discover(GameFeed.POPULAR, List.of(), 1);
        clock.advance(Duration.ofHours(7));
        service.discover(GameFeed.POPULAR, List.of(), 1);

        verify(igdb, times(2)).popular(List.of());
    }
}
