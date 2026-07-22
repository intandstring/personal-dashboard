package com.dashboard.modules.watching;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WatchingService {

    private static final Duration SEARCH_CACHE_TTL = Duration.ofMinutes(10);
    private static final int SEARCH_CACHE_MAX = 100;

    private final WatchItemRepository repository;
    private final WatchStatusRepository statusRepository;
    private final TmdbClient tmdb;
    private final Clock clock;
    private final Map<String, CachedSearch> searchCache = new ConcurrentHashMap<>();

    @Autowired
    public WatchingService(WatchItemRepository repository,
                           WatchStatusRepository statusRepository,
                           TmdbClient tmdb) {
        this(repository, statusRepository, tmdb, Clock.systemUTC());
    }

    WatchingService(WatchItemRepository repository, WatchStatusRepository statusRepository,
                    TmdbClient tmdb, Clock clock) {
        this.repository = repository;
        this.statusRepository = statusRepository;
        this.tmdb = tmdb;
        this.clock = clock;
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
                request.season(), request.episode(), request.totalSeasons(),
                request.startedAt(), request.endedAt(), request.notes());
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
                request.overview(), request.rating(), request.season(), request.episode(),
                request.totalSeasons(), request.startedAt(), request.endedAt(), request.notes());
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
        Instant now = clock.instant();
        CachedSearch cached = searchCache.get(key);
        if (cached != null && cached.fetchedAt().plus(SEARCH_CACHE_TTL).isAfter(now)) {
            return cached.results();
        }
        // Stale queries are never revisited, so cap the map rather than let a
        // long typing session grow it without bound.
        if (searchCache.size() > SEARCH_CACHE_MAX) {
            searchCache.clear();
        }
        List<MediaSearchResultDto> fresh = tmdb.search(trimmed);
        searchCache.put(key, new CachedSearch(fresh, now));
        return fresh;
    }

    /** Season count for a series the user just picked; null when unknown. */
    public Integer seasonCount(int tmdbId) {
        return tmdb.seasonCount(tmdbId);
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

    private record CachedSearch(List<MediaSearchResultDto> results, Instant fetchedAt) {}
}
