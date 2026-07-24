package com.dashboard.modules.watching;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * Unit tests for the rules the API enforces on top of the schema: which media
 * type may carry episode progress, which statuses may carry an end date, and
 * the search / trending / provider caches.
 */
class WatchingServiceTest {

    private WatchItemRepository repository;
    private WatchStatusRepository statusRepository;
    private TmdbClient tmdb;
    private MutableClock clock;
    private WatchingService service;

    /** A clock the test moves by hand, so cache expiry needs no sleeping. */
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
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(WatchItemRepository.class);
        statusRepository = Mockito.mock(WatchStatusRepository.class);
        tmdb = Mockito.mock(TmdbClient.class);
        clock = new MutableClock();
        service = new WatchingService(repository, statusRepository, tmdb, clock, "US");
    }

    /** Lookup rows have no public constructor; the tests need one anyway. */
    private static WatchStatus status(String code, String label, String endDateLabel) {
        try {
            WatchStatus status = new WatchStatus();
            setField(status, "code", code);
            setField(status, "label", label);
            setField(status, "endDateLabel", endDateLabel);
            return status;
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

    private void knownStatus(String code, String label, String endDateLabel) {
        when(statusRepository.existsById(code)).thenReturn(true);
        when(statusRepository.findById(code))
                .thenReturn(Optional.of(status(code, label, endDateLabel)));
    }

    private static WatchItemRequest request(String title, String mediaType, String status) {
        return new WatchItemRequest(title, mediaType, status, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null);
    }

    @Test
    void rejectsEpisodeProgressOnAFilm() {
        knownStatus("WATCHING", "Watching", null);
        WatchItemRequest request = new WatchItemRequest(
                "Dune", WatchItem.MOVIE, "WATCHING", null, null, null, null, null,
                null, 1, 3, null, null, null, null, null, null);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("A film has no season or episode");
        verify(repository, never()).save(any());
    }

    @Test
    void allowsEpisodeProgressOnASeries() {
        knownStatus("WATCHING", "Watching", null);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        WatchItemRequest request = new WatchItemRequest(
                "Severance", WatchItem.TV, "WATCHING", null, null, null, null, null,
                null, 2, 5, 2, null, null, null, null, null);

        WatchItemDto created = service.create(request);

        assertThat(created.season()).isEqualTo(2);
        assertThat(created.episode()).isEqualTo(5);
    }

    @Test
    void storesPerSeasonEpisodeCounts() {
        knownStatus("WATCHING", "Watching", null);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        Map<Integer, Integer> counts = Map.of(1, 8, 2, 10);
        WatchItemRequest request = new WatchItemRequest(
                "Severance", WatchItem.TV, "WATCHING", 95396, null, null, null, null,
                8.4, 2, 5, 2, counts, null, null, null, null);

        WatchItemDto created = service.create(request);

        assertThat(created.seasonEpisodeCounts()).isEqualTo(counts);
        assertThat(created.tmdbRating()).isEqualTo(8.4);
    }

    @Test
    void rejectsEndDateOnAStatusThatHasNone() {
        knownStatus("WATCHING", "Watching", null);
        WatchItemRequest request = new WatchItemRequest(
                "Severance", WatchItem.TV, "WATCHING", null, null, null, null, null,
                null, null, null, null, null, null, null, LocalDate.of(2026, 7, 1), null);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot have an end date");
        verify(repository, never()).save(any());
    }

    @Test
    void allowsEndDateOnAStatusThatNamesOne() {
        knownStatus("FINISHED", "Finished", "Finished");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        WatchItemRequest request = new WatchItemRequest(
                "Dune", WatchItem.MOVIE, "FINISHED", null, null, null, null, null,
                null, null, null, null, null, null, null, LocalDate.of(2026, 7, 1), null);

        assertThat(service.create(request).endedAt()).isEqualTo(LocalDate.of(2026, 7, 1));
    }

    @Test
    void rejectsUnknownMediaType() {
        assertThatThrownBy(() -> service.create(request("Thing", "PODCAST", "WATCHING")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unknown media type");
        verify(repository, never()).save(any());
    }

    @Test
    void rejectsUnknownStatus() {
        when(statusRepository.existsById("NOPE")).thenReturn(false);

        assertThatThrownBy(() -> service.create(request("Dune", WatchItem.MOVIE, "NOPE")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unknown watch status");
    }

    @Test
    void rejectsATitleAlreadyOnTheList() {
        knownStatus("WATCHLIST", "Watchlist", null);
        when(repository.existsByMediaTypeAndTmdbId(WatchItem.TV, 95396)).thenReturn(true);
        WatchItemRequest request = new WatchItemRequest(
                "Severance", WatchItem.TV, "WATCHLIST", 95396, null, null, null, null,
                null, null, null, null, null, null, null, null, null);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already on your list");
        verify(repository, never()).save(any());
    }

    /** A hand-typed row carries no TMDB id, so duplicates are none of our business. */
    @Test
    void allowsRepeatedHandTypedTitles() {
        knownStatus("WATCHLIST", "Watchlist", null);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.create(request("Home video", WatchItem.MOVIE, "WATCHLIST"));

        verify(repository).save(any());
        verify(repository, never()).existsByMediaTypeAndTmdbId(anyString(), any());
    }

    @Test
    void deleteMissingThrowsNotFound() {
        when(repository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void searchRejectsAShortQuery() {
        assertThatThrownBy(() -> service.search("a"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("at least 2 characters");
        verifyNoInteractions(tmdb);
    }

    @Test
    void repeatedSearchIsServedFromCache() {
        List<MediaSearchResultDto> hits = List.of(new MediaSearchResultDto(
                95396, WatchItem.TV, "Severance", 2022, "/a.jpg", null, 8.4));
        when(tmdb.search("severance")).thenReturn(hits);

        assertThat(service.search("severance")).isEqualTo(hits);
        // Different case and spacing, same query as far as the cache is concerned.
        assertThat(service.search("  Severance ")).isEqualTo(hits);

        verify(tmdb, times(1)).search("severance");
    }

    @Test
    void cachedSearchExpires() {
        when(tmdb.search("severance")).thenReturn(List.of());

        service.search("severance");
        clock.advance(Duration.ofMinutes(11));
        service.search("severance");

        verify(tmdb, times(2)).search("severance");
    }

    @Test
    void trendingIsCachedThenExpires() {
        List<MediaSearchResultDto> hits = List.of(new MediaSearchResultDto(
                1, WatchItem.MOVIE, "Dune", 2021, "/d.jpg", null, 8.0));
        when(tmdb.trending(null, 1)).thenReturn(hits);

        assertThat(service.discover(WatchFeed.TRENDING, null, 1).results()).isEqualTo(hits);
        assertThat(service.discover(WatchFeed.TRENDING, null, 1).results()).isEqualTo(hits);
        verify(tmdb, times(1)).trending(null, 1);

        clock.advance(Duration.ofHours(4));
        service.discover(WatchFeed.TRENDING, null, 1);
        verify(tmdb, times(2)).trending(null, 1);
    }

    /** Each page is its own upstream call and its own cache entry. */
    @Test
    void trendingPagesAreCachedSeparately() {
        when(tmdb.trending(null, 1)).thenReturn(List.of(new MediaSearchResultDto(
                1, WatchItem.MOVIE, "Page one", 2021, null, null, 8.0)));
        when(tmdb.trending(null, 2)).thenReturn(List.of(new MediaSearchResultDto(
                2, WatchItem.MOVIE, "Page two", 2021, null, null, 7.0)));

        assertThat(service.discover(WatchFeed.TRENDING, null, 1).results().get(0).title())
                .isEqualTo("Page one");
        assertThat(service.discover(WatchFeed.TRENDING, null, 2).results().get(0).title())
                .isEqualTo("Page two");
    }

    /** Narrowing to films must not be answered from the "both" cache entry. */
    @Test
    void mediaTypesAreCachedSeparately() {
        when(tmdb.trending(null, 1)).thenReturn(List.of());
        when(tmdb.trending(WatchItem.MOVIE, 1)).thenReturn(List.of());

        service.discover(WatchFeed.TRENDING, null, 1);
        service.discover(WatchFeed.TRENDING, WatchItem.MOVIE, 1);

        verify(tmdb, times(1)).trending(null, 1);
        verify(tmdb, times(1)).trending(WatchItem.MOVIE, 1);
    }

    /**
     * Top rated has no combined endpoint upstream, so "both" is two calls the
     * service merges by score rather than a side the user is forced to pick.
     */
    @Test
    void topRatedForBothTypesMergesByScore() {
        when(tmdb.topRated(WatchItem.MOVIE, 1)).thenReturn(List.of(new MediaSearchResultDto(
                1, WatchItem.MOVIE, "Good film", 2021, null, null, 8.1)));
        when(tmdb.topRated(WatchItem.TV, 1)).thenReturn(List.of(new MediaSearchResultDto(
                2, WatchItem.TV, "Better series", 2022, null, null, 9.2)));

        List<MediaSearchResultDto> merged =
                service.discover(WatchFeed.TOP_RATED, null, 1).results();

        assertThat(merged).extracting(MediaSearchResultDto::title)
                .containsExactly("Better series", "Good film");
    }

    /** One type asks one endpoint — no merge, no second call. */
    @Test
    void topRatedForOneTypeAsksOnlyThatEndpoint() {
        when(tmdb.topRated(WatchItem.TV, 1)).thenReturn(List.of());

        service.discover(WatchFeed.TOP_RATED, WatchItem.TV, 1);

        verify(tmdb, times(1)).topRated(WatchItem.TV, 1);
        verify(tmdb, times(0)).topRated(WatchItem.MOVIE, 1);
    }

    @Test
    void rejectsAnUnknownFeed() {
        assertThatThrownBy(() -> service.discover("NONSENSE", null, 1))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unknown watch feed");
    }

    @Test
    void rejectsAnUnknownMediaTypeOnDiscover() {
        assertThatThrownBy(() -> service.discover(WatchFeed.TRENDING, "PODCAST", 1))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unknown media type");
    }

    /** A stale page number lands on a real page instead of a 400. */
    @Test
    void clampsOutOfRangePages() {
        when(tmdb.trending(null, 5)).thenReturn(List.of());

        assertThat(service.discover(WatchFeed.TRENDING, null, 99).page()).isEqualTo(5);
        verify(tmdb).trending(null, 5);
    }

    @Test
    void providersUseTheConfiguredRegionAndCache() {
        List<WatchProviderDto> provs = List.of(new WatchProviderDto("Netflix", "/n.jpg"));
        when(tmdb.watchProviders(WatchItem.TV, 95396, "US")).thenReturn(provs);

        assertThat(service.providers(WatchItem.TV, 95396)).isEqualTo(provs);
        service.providers(WatchItem.TV, 95396);

        verify(tmdb, times(1)).watchProviders(WatchItem.TV, 95396, "US");
    }

    @Test
    void providersRejectAnUnknownMediaType() {
        assertThatThrownBy(() -> service.providers("PODCAST", 1))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unknown media type");
        verifyNoInteractions(tmdb);
    }
}
