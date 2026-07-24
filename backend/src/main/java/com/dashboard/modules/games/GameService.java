package com.dashboard.modules.games;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import com.dashboard.core.lookup.LookupDto;
import com.dashboard.core.page.PageDto;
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
    /** Feeds times platform selections — small, but not unbounded. */
    private static final int FEED_CACHE_MAX = 50;

    private final GameRepository repository;
    private final GamePlatformRepository platformRepository;
    private final GameStatusRepository statusRepository;
    private final IgdbClient igdb;
    private final Clock clock;
    private final Map<String, CachedSearch> searchCache = new ConcurrentHashMap<>();
    /** Keyed by feed plus the platform selection it was fetched for. */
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
        requireStartDateAllowed(request);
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

    /**
     * A start date only belongs on a status that tracks one — a backlog game
     * hasn't been started. Same shape as the end-date rule, so the field the UI
     * hides can't be smuggled back in through the API.
     */
    private void requireStartDateAllowed(GameRequest request) {
        if (request.startedAt() == null) {
            return;
        }
        GameStatus status = statusRepository.findById(request.status()).orElseThrow();
        if (!status.tracksStarted()) {
            throw new BadRequestException(
                    "A game with status '%s' has no start date".formatted(status.getLabel()));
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
        // Fetched once for the whole page of results rather than per hit.
        List<GamePlatform> known = platformRepository.findAllByOrderBySortOrderAsc();
        List<GameSearchResultDto> fresh = igdb.search(trimmed).stream()
                .map(g -> toSearchResult(g, known, List.of()))
                .toList();
        searchCache.put(key, new CachedSearch(fresh, now));
        return fresh;
    }

    /**
     * Turns IGDB's platform slugs into one of our platform codes. The mapping
     * lives in {@code game_platform.igdb_slug}, so a new console is an INSERT.
     * A game on several platforms resolves to the first of ours that matches in
     * display order, which is the one the user is most likely to mean.
     *
     * @param preferred platform codes to try before the rest — the discovery
     *                  filter's selection. A game on both a console and PC,
     *                  found while filtering to consoles, must offer the
     *                  console: filing it under PC is precisely what the user
     *                  filtered PC out to avoid.
     */
    private static GameSearchResultDto toSearchResult(
            IgdbClient.IgdbGame game, List<GamePlatform> known, List<String> preferred) {
        String platformCode = matchPlatform(
                known.stream().filter(p -> preferred.contains(p.getCode())), game);
        if (platformCode == null) {
            platformCode = matchPlatform(known.stream(), game);
        }
        return new GameSearchResultDto(
                game.id(), game.name(), game.releasedAt(), game.coverImageId(), platformCode,
                game.aggregatedRating(), game.developer());
    }

    /** The first candidate platform this game is actually available on. */
    private static String matchPlatform(
            java.util.stream.Stream<GamePlatform> candidates, IgdbClient.IgdbGame game) {
        return candidates
                .filter(p -> p.getIgdbSlug() != null
                        && game.platformSlugs().contains(p.getIgdbSlug()))
                .map(GamePlatform::getCode)
                .findFirst()
                .orElse(null);
    }

    /**
     * One of the discovery feeds behind the Playing Next widget. Cached for
     * {@link #FEED_CACHE_TTL}: these lists are the same for every viewer and
     * move slowly, so a dashboard left open all day costs a handful of calls.
     */
    @Transactional(readOnly = true)
    public PageDto<GameSearchResultDto> discover(
            String feed, List<String> platforms, Integer page) {
        if (!GameFeed.isKnown(feed)) {
            throw new BadRequestException("Unknown game feed '%s'".formatted(feed));
        }
        List<String> codes = platforms == null ? List.of() : platforms.stream().sorted().toList();
        List<String> slugs = platformSlugs(codes);
        // The selection is part of the question, so it has to be part of the key.
        // The page is not: one fetch holds every page, and the service slices.
        String key = feed + "|" + String.join(",", codes);
        Instant now = clock.instant();
        CachedSearch cached = feedCache.get(key);
        if (cached != null && cached.fetchedAt().plus(FEED_CACHE_TTL).isAfter(now)) {
            return pageOf(cached.results(), page);
        }
        List<IgdbClient.IgdbGame> games = switch (feed) {
            case GameFeed.UPCOMING -> igdb.upcoming(slugs);
            case GameFeed.TOP_RATED -> igdb.topRated(slugs);
            default -> igdb.popular(slugs);
        };
        // Resolve the platform against the filter first: a game on both a
        // console and PC, found while filtering to consoles, should offer the
        // console — otherwise Add would file it under PC, which is the platform
        // you just said you didn't want.
        List<GamePlatform> known = platformRepository.findAllByOrderBySortOrderAsc();
        List<GameSearchResultDto> fresh =
                games.stream().map(g -> toSearchResult(g, known, codes)).toList();
        if (feedCache.size() > FEED_CACHE_MAX) {
            feedCache.clear();
        }
        feedCache.put(key, new CachedSearch(fresh, now));
        return pageOf(fresh, page);
    }

    /**
     * Slices one page out of a fetched feed. The whole feed is fetched in a
     * single upstream call, so paging costs nothing and the page count reflects
     * what actually came back — a heavily filtered feed honestly reports fewer
     * pages rather than offering empty ones.
     */
    private static PageDto<GameSearchResultDto> pageOf(
            List<GameSearchResultDto> all, Integer requested) {
        int totalPages = Math.max(
                1, (int) Math.ceil(all.size() / (double) IgdbClient.FEED_PAGE_SIZE));
        totalPages = Math.min(totalPages, PageDto.MAX_PAGES);
        int page = Math.min(PageDto.clampPage(requested), totalPages);
        int from = (page - 1) * IgdbClient.FEED_PAGE_SIZE;
        int to = Math.min(from + IgdbClient.FEED_PAGE_SIZE, all.size());
        List<GameSearchResultDto> slice = from >= all.size() ? List.of() : all.subList(from, to);
        return new PageDto<>(slice, page, totalPages);
    }

    /**
     * Turns our platform codes into the IGDB slugs a feed filters on, via the
     * same {@code game_platform.igdb_slug} mapping search results use — so the
     * filter chips and the search platform pre-selection can never disagree.
     * A platform with no slug mapped simply cannot be filtered on.
     */
    private List<String> platformSlugs(List<String> codes) {
        if (codes.isEmpty()) {
            return List.of();
        }
        List<GamePlatform> known = platformRepository.findAllByOrderBySortOrderAsc();
        for (String code : codes) {
            if (known.stream().noneMatch(p -> p.getCode().equals(code))) {
                throw new BadRequestException("Unknown game platform '%s'".formatted(code));
            }
        }
        return known.stream()
                .filter(p -> codes.contains(p.getCode()))
                .map(GamePlatform::getIgdbSlug)
                .filter(s -> s != null && !s.isBlank())
                .toList();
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
