package com.dashboard.modules.watching;

import com.dashboard.core.cache.TtlCache;
import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import com.dashboard.core.page.PageDto;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WatchingService {

    private static final Duration SEARCH_CACHE_TTL = Duration.ofMinutes(10);
    private static final int SEARCH_CACHE_MAX = 100;
    /** Trending shifts slowly; a few hours keeps the widget cheap on refreshes. */
    private static final Duration TRENDING_CACHE_TTL = Duration.ofHours(3);
    /** Feeds times media types times pages — small, but not unbounded. */
    private static final int TRENDING_CACHE_MAX = 60;
    /** Streaming availability rarely changes within a day. */
    private static final Duration PROVIDERS_CACHE_TTL = Duration.ofHours(24);
    private static final int PROVIDERS_CACHE_MAX = 200;

    private final WatchItemRepository repository;
    private final WatchStatusRepository statusRepository;
    private final TmdbClient tmdb;
    private final String region;
    private final TtlCache<String, List<MediaSearchResultDto>> searchCache;
    private final TtlCache<String, List<WatchProviderDto>> providersCache;
    /** Keyed by feed, media type and page. */
    private final TtlCache<String, List<MediaSearchResultDto>> trendingCache;

    @Autowired
    public WatchingService(WatchItemRepository repository,
                           WatchStatusRepository statusRepository,
                           TmdbClient tmdb,
                           @Value("${tmdb.region:US}") String region) {
        this(repository, statusRepository, tmdb, Clock.systemUTC(), region);
    }

    WatchingService(WatchItemRepository repository, WatchStatusRepository statusRepository,
                    TmdbClient tmdb, Clock clock, String region) {
        this.repository = repository;
        this.statusRepository = statusRepository;
        this.tmdb = tmdb;
        this.region = region == null || region.isBlank() ? "US" : region.trim();
        this.searchCache = new TtlCache<>(clock, SEARCH_CACHE_TTL, SEARCH_CACHE_MAX);
        this.providersCache = new TtlCache<>(clock, PROVIDERS_CACHE_TTL, PROVIDERS_CACHE_MAX);
        this.trendingCache = new TtlCache<>(clock, TRENDING_CACHE_TTL, TRENDING_CACHE_MAX);
    }

    @Transactional(readOnly = true)
    public List<WatchItemDto> list(String status) {
        if (status != null) {
            requireKnownStatus(status);
        }
        List<WatchItem> items = status == null
                ? repository.findAllByOrderByTitleAsc()
                : repository.findByStatusOrderByTitleAsc(status);
        return items.stream().map(WatchItemDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<WatchStatusDto> listStatuses() {
        return statusRepository.findAllByOrderBySortOrderAsc().stream()
                .map(WatchStatusDto::from)
                .toList();
    }

    @Transactional
    public WatchItemDto create(WatchItemRequest request) {
        validate(request);
        if (request.tmdbId() != null
                && repository.existsByMediaTypeAndTmdbId(request.mediaType(), request.tmdbId())) {
            throw new BadRequestException("“%s” is already on your list".formatted(request.title()));
        }
        WatchItem item = new WatchItem(
                request.title(), request.mediaType(), request.status(), request.tmdbId(),
                request.posterPath(), request.releaseYear(), request.overview(), request.rating(),
                request.tmdbRating(), request.season(), request.episode(), request.totalSeasons(),
                request.seasonEpisodeCounts(), request.seriesEnded(), request.startedAt(),
                request.endedAt(), request.notes());
        return WatchItemDto.from(repository.save(item));
    }

    @Transactional
    public WatchItemDto update(Long id, WatchItemRequest request) {
        WatchItem item = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Watch item %d not found".formatted(id)));
        // Media type is fixed at creation, so validate against the stored one:
        // a request claiming a film cannot strip a series of its progress rules.
        validate(request, item.getMediaType());
        item.update(
                request.title(), request.status(), request.posterPath(), request.releaseYear(),
                request.overview(), request.rating(), request.tmdbRating(), request.season(),
                request.episode(), request.totalSeasons(), request.seasonEpisodeCounts(),
                request.seriesEnded(), request.startedAt(), request.endedAt(), request.notes());
        return WatchItemDto.from(item);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Watch item %d not found".formatted(id));
        }
        repository.deleteById(id);
    }

    /**
     * Cached for {@link #SEARCH_CACHE_TTL}: typing in the search box fires a
     * request per debounced keystroke, and TMDB's rate limit is per IP — so a
     * repeated query costs nothing. Keys are normalised, so "Alien" and "alien"
     * share an entry.
     */
    public List<MediaSearchResultDto> search(String query) {
        String trimmed = query == null ? "" : query.trim();
        if (trimmed.length() < 2) {
            throw new BadRequestException("Title search needs at least 2 characters");
        }
        String key = trimmed.toLowerCase(Locale.ROOT);
        return searchCache.get(key, () -> tmdb.search(trimmed));
    }

    /**
     * Season count plus per-season episode counts for a series the user just
     * picked, so the widget can later show "E5 of 10" and roll into the next
     * season offline.
     */
    public TmdbClient.SeriesInfo seriesInfo(int tmdbId) {
        return tmdb.seriesInfo(tmdbId);
    }

    /**
     * A page of one discovery feed, optionally narrowed to films or series.
     * Cached for {@link #TRENDING_CACHE_TTL} per feed/type/page: these lists are
     * the same for every viewer, so one upstream call serves them all.
     *
     * @param mediaType MOVIE, TV, or null for both
     */
    public PageDto<MediaSearchResultDto> discover(String feed, String mediaType, Integer page) {
        if (!WatchFeed.isKnown(feed)) {
            throw new BadRequestException("Unknown watch feed '%s'".formatted(feed));
        }
        String type = mediaType == null || mediaType.isBlank() ? null : mediaType;
        if (type != null && !WatchItem.MOVIE.equals(type) && !WatchItem.TV.equals(type)) {
            throw new BadRequestException(
                    "Unknown media type '%s' — expected MOVIE or TV".formatted(type));
        }
        int wanted = PageDto.clampPage(page);
        String key = feed + "|" + (type == null ? "ALL" : type) + "|" + wanted;
        List<MediaSearchResultDto> fresh = trendingCache.get(key, () -> WatchFeed.TRENDING.equals(feed)
                ? tmdb.trending(type, wanted)
                : topRated(type, wanted));
        return new PageDto<>(fresh, wanted, PageDto.MAX_PAGES);
    }

    /**
     * Top rated has no combined endpoint, so "both" is two calls merged by
     * score — TMDB would otherwise force the user to pick a side just to see
     * the best-reviewed things.
     */
    private List<MediaSearchResultDto> topRated(String mediaType, int page) {
        if (mediaType != null) {
            return tmdb.topRated(mediaType, page);
        }
        List<MediaSearchResultDto> both = new java.util.ArrayList<>(
                tmdb.topRated(WatchItem.MOVIE, page));
        both.addAll(tmdb.topRated(WatchItem.TV, page));
        both.sort(java.util.Comparator.comparing(
                (MediaSearchResultDto r) -> r.voteAverage() == null ? 0.0 : r.voteAverage())
                .reversed());
        return List.copyOf(both);
    }

    /**
     * Where a title streams, for the configured {@code tmdb.region}. Cached per
     * title for {@link #PROVIDERS_CACHE_TTL} because availability barely moves
     * within a day and a card may be reopened repeatedly.
     */
    public List<WatchProviderDto> providers(String mediaType, int tmdbId) {
        if (!WatchItem.MOVIE.equals(mediaType) && !WatchItem.TV.equals(mediaType)) {
            throw new BadRequestException(
                    "Unknown media type '%s' — expected MOVIE or TV".formatted(mediaType));
        }
        String key = mediaType + ":" + tmdbId;
        return providersCache.get(key, () -> tmdb.watchProviders(mediaType, tmdbId, region));
    }

    private void validate(WatchItemRequest request) {
        validate(request, request.mediaType());
    }

    private void validate(WatchItemRequest request, String mediaType) {
        if (!WatchItem.MOVIE.equals(mediaType) && !WatchItem.TV.equals(mediaType)) {
            throw new BadRequestException(
                    "Unknown media type '%s' — expected MOVIE or TV".formatted(mediaType));
        }
        requireKnownStatus(request.status());
        requireProgressAllowed(request, mediaType);
        requireEndDateAllowed(request);
    }

    private void requireKnownStatus(String status) {
        if (!statusRepository.existsById(status)) {
            throw new BadRequestException("Unknown watch status '%s'".formatted(status));
        }
    }

    /**
     * Episode progress only means something for a series. The dialog hides the
     * fields for a film; this is the guard for anything calling the API
     * directly, and it keeps the DB check constraint from ever firing.
     */
    private void requireProgressAllowed(WatchItemRequest request, String mediaType) {
        if (WatchItem.MOVIE.equals(mediaType)
                && (request.season() != null || request.episode() != null)) {
            throw new BadRequestException("A film has no season or episode");
        }
    }

    /**
     * Only statuses that name an end date may carry one, so something still on
     * the watchlist can never hold a stale finish date. Same rule as games.
     */
    private void requireEndDateAllowed(WatchItemRequest request) {
        if (request.endedAt() == null) {
            return;
        }
        WatchStatus status = statusRepository.findById(request.status()).orElseThrow();
        if (!status.hasEndDate()) {
            throw new BadRequestException(
                    "An item with status '%s' cannot have an end date".formatted(status.getLabel()));
        }
    }
}
