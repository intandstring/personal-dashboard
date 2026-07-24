package com.dashboard.modules.games;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import com.dashboard.core.lookup.LookupDto;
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
public class GameService {

    private static final Duration SEARCH_CACHE_TTL = Duration.ofMinutes(10);
    private static final int SEARCH_CACHE_MAX = 100;
    /** Discovery feeds shift over days, not minutes. */
    private static final Duration FEED_CACHE_TTL = Duration.ofHours(6);

    private final GameRepository repository;
    private final GamePlatformRepository platformRepository;
    private final GameStatusRepository statusRepository;
    private final IgdbClient igdb;
    private final Clock clock;
    private final Map<String, CachedSearch> searchCache = new ConcurrentHashMap<>();
    /** Keyed by feed; bounded by the handful of feeds that exist. */
    private final Map<String, CachedSearch> feedCache = new ConcurrentHashMap<>();

    @Autowired
    public GameService(GameRepository repository,
                       GamePlatformRepository platformRepository,
                       GameStatusRepository statusRepository,
                       IgdbClient igdb) {
        this(repository, platformRepository, statusRepository, igdb, Clock.systemUTC());
    }

    GameService(GameRepository repository, GamePlatformRepository platformRepository,
                GameStatusRepository statusRepository, IgdbClient igdb, Clock clock) {
        this.repository = repository;
        this.platformRepository = platformRepository;
        this.statusRepository = statusRepository;
        this.igdb = igdb;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<GameDto> list(String status) {
        if (status != null) {
            requireKnownStatus(status);
        }
        List<Game> games = status == null
                ? repository.findAllByOrderByTitleAsc()
                : repository.findByStatusOrderByTitleAsc(status);
        return games.stream().map(GameDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<LookupDto> listPlatforms() {
        return platformRepository.findAllByOrderBySortOrderAsc().stream()
                .map(p -> new LookupDto(p.getCode(), p.getLabel(), p.getIcon(), p.isDefault()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<GameStatusDto> listStatuses() {
        return statusRepository.findAllByOrderBySortOrderAsc().stream()
                .map(GameStatusDto::from)
                .toList();
    }

    private void requireKnownStatus(String status) {
        if (!statusRepository.existsById(status)) {
            throw new BadRequestException("Unknown game status '%s'".formatted(status));
        }
    }

    private void requireValidLookups(GameRequest request) {
        requireKnownStatus(request.status());
        if (request.platform() != null && !platformRepository.existsById(request.platform())) {
            throw new BadRequestException("Unknown game platform '%s'".formatted(request.platform()));
        }
        requireEndDateAllowed(request);
    }

    /**
     * Only statuses that name an end date may carry one, so a backlogged game
     * can never hold a stale finish date. The UI hides the field for the rest;
     * this is the guard for anything talking to the API directly.
     */
    private void requireEndDateAllowed(GameRequest request) {
        if (request.endedAt() == null) {
            return;
        }
        GameStatus status = statusRepository.findById(request.status()).orElseThrow();
        if (!status.hasEndDate()) {
            throw new BadRequestException(
                    "A game with status '%s' cannot have an end date".formatted(status.getLabel()));
        }
    }

    @Transactional
    public GameDto create(GameRequest request) {
        requireValidLookups(request);
        if (request.igdbId() != null && repository.existsByIgdbId(request.igdbId())) {
            throw new BadRequestException(
                    "“%s” is already in your library".formatted(request.title()));
        }
        Game game = new Game(
                request.title(), request.platform(), request.status(), request.rating(),
                request.hoursPlayed(), request.startedAt(), request.endedAt(), request.notes(),
                request.igdbId(), request.igdbCoverId(), request.releasedAt(),
                request.igdbRating(), request.developer(), request.hoursToBeat());
        return GameDto.from(repository.save(game));
    }

    @Transactional
    public GameDto update(Long id, GameRequest request) {
        requireValidLookups(request);
        Game game = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Game %d not found".formatted(id)));
        game.update(
                request.title(), request.platform(), request.status(), request.rating(),
                request.hoursPlayed(), request.startedAt(), request.endedAt(), request.notes(),
                request.igdbCoverId(), request.releasedAt(),
                request.igdbRating(), request.developer(), request.hoursToBeat());
        return GameDto.from(game);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Game %d not found".formatted(id));
        }
        repository.deleteById(id);
    }

    /**
     * IGDB search for the Add-game dialog. Cached for {@link #SEARCH_CACHE_TTL}
     * because the box fires a request per debounced keystroke and IGDB's free
     * tier allows only 4 requests a second — the cache is what keeps a fast
     * typist comfortably inside that.
     */
    @Transactional(readOnly = true)
    public List<GameSearchResultDto> search(String query) {
        String trimmed = query == null ? "" : query.trim();
        if (trimmed.length() < 2) {
            throw new BadRequestException("Game search needs at least 2 characters");
        }
        String key = trimmed.toLowerCase(Locale.ROOT);
        Instant now = clock.instant();
        CachedSearch cached = searchCache.get(key);
        if (cached != null && cached.fetchedAt().plus(SEARCH_CACHE_TTL).isAfter(now)) {
            return cached.results();
        }
        if (searchCache.size() > SEARCH_CACHE_MAX) {
            searchCache.clear();
        }
        List<GameSearchResultDto> fresh = igdb.search(trimmed).stream()
                .map(this::toSearchResult)
                .toList();
        searchCache.put(key, new CachedSearch(fresh, now));
        return fresh;
    }

    /**
     * Turns IGDB's platform slugs into one of our platform codes. The mapping
     * lives in {@code game_platform.igdb_slug}, so a new console is an INSERT.
     * A game on several platforms resolves to the first of ours that matches in
     * display order, which is the one the user is most likely to mean.
     */
    private GameSearchResultDto toSearchResult(IgdbClient.IgdbGame game) {
        String platformCode = platformRepository.findAllByOrderBySortOrderAsc().stream()
                .filter(p -> p.getIgdbSlug() != null
                        && game.platformSlugs().contains(p.getIgdbSlug()))
                .map(GamePlatform::getCode)
                .findFirst()
                .orElse(null);
        return new GameSearchResultDto(
                game.id(), game.name(), game.releasedAt(), game.coverImageId(), platformCode,
                game.aggregatedRating(), game.developer());
    }

    /**
     * One of the discovery feeds behind the Playing Next widget. Cached for
     * {@link #FEED_CACHE_TTL}: these lists are the same for every viewer and
     * move slowly, so a dashboard left open all day costs a handful of calls.
     */
    @Transactional(readOnly = true)
    public List<GameSearchResultDto> discover(String feed) {
        if (!GameFeed.isKnown(feed)) {
            throw new BadRequestException("Unknown game feed '%s'".formatted(feed));
        }
        Instant now = clock.instant();
        CachedSearch cached = feedCache.get(feed);
        if (cached != null && cached.fetchedAt().plus(FEED_CACHE_TTL).isAfter(now)) {
            return cached.results();
        }
        List<IgdbClient.IgdbGame> games = switch (feed) {
            case GameFeed.UPCOMING -> igdb.upcoming();
            case GameFeed.TOP_RATED -> igdb.topRated();
            default -> igdb.popular();
        };
        List<GameSearchResultDto> fresh = games.stream().map(this::toSearchResult).toList();
        feedCache.put(feed, new CachedSearch(fresh, now));
        return fresh;
    }

    /**
     * How long the picked game takes to beat, in hours. Its own call (IGDB keeps
     * this on a separate endpoint) made only for the one game the user picks,
     * not every search hit, so it stays well inside the free tier's rate limit.
     * Best-effort — null when IGDB has no figure or isn't configured.
     */
    @Transactional(readOnly = true)
    public Integer timeToBeat(int igdbId) {
        return igdb.timeToBeat(igdbId);
    }

    private record CachedSearch(List<GameSearchResultDto> results, Instant fetchedAt) {}
}
