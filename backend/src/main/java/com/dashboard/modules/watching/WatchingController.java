package com.dashboard.modules.watching;

import com.dashboard.core.page.PageDto;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/watching")
public class WatchingController {

    private final WatchingService watchingService;

    public WatchingController(WatchingService watchingService) {
        this.watchingService = watchingService;
    }

    @GetMapping
    public List<WatchItemDto> list(@RequestParam(required = false) String status) {
        return watchingService.list(status);
    }

    @GetMapping("/statuses")
    public List<WatchStatusDto> statuses() {
        return watchingService.listStatuses();
    }

    @GetMapping("/search")
    public List<MediaSearchResultDto> search(@RequestParam String query) {
        return watchingService.search(query);
    }

    /**
     * A page of a discovery feed for the Discover widget.
     *
     * @param feed      one of WatchFeed's codes
     * @param mediaType MOVIE or TV to narrow it; omitted means both
     * @param page      1-based, clamped to the feed's page cap
     */
    @GetMapping("/discover")
    public PageDto<MediaSearchResultDto> discover(
            @RequestParam String feed,
            @RequestParam(required = false) String mediaType,
            @RequestParam(required = false) Integer page) {
        return watchingService.discover(feed, mediaType, page);
    }

    /**
     * Season count and per-season episode counts for a picked series; its own
     * call so search stays one request.
     */
    @GetMapping("/series/{tmdbId}/seasons")
    public SeriesInfoDto seasons(@PathVariable int tmdbId) {
        TmdbClient.SeriesInfo info = watchingService.seriesInfo(tmdbId);
        return new SeriesInfoDto(info.totalSeasons(), info.episodeCounts(), info.seriesEnded());
    }

    /** A record rather than a Map: TMDB can legitimately report no season count. */
    public record SeriesInfoDto(
            Integer totalSeasons, Map<Integer, Integer> episodeCounts, Boolean seriesEnded) {}

    /** Streaming availability for a title, in the configured region. */
    @GetMapping("/{mediaType}/{tmdbId}/providers")
    public List<WatchProviderDto> providers(@PathVariable String mediaType,
                                            @PathVariable int tmdbId) {
        return watchingService.providers(mediaType, tmdbId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WatchItemDto create(@RequestBody @Valid WatchItemRequest request) {
        return watchingService.create(request);
    }

    @PutMapping("/{id}")
    public WatchItemDto update(@PathVariable Long id, @RequestBody @Valid WatchItemRequest request) {
        return watchingService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        watchingService.delete(id);
    }
}
