package com.dashboard.modules.games;

import com.dashboard.core.lookup.LookupDto;
import com.dashboard.core.page.PageDto;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/games")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping
    public List<GameDto> list(@RequestParam(required = false) String status) {
        return gameService.list(status);
    }

    @GetMapping("/platforms")
    public List<LookupDto> platforms() {
        return gameService.listPlatforms();
    }

    @GetMapping("/statuses")
    public List<GameStatusDto> statuses() {
        return gameService.listStatuses();
    }

    @GetMapping("/search")
    public List<GameSearchResultDto> search(@RequestParam String query) {
        return gameService.search(query);
    }

    /**
     * A discovery feed for the Playing Next widget — one of GameFeed's codes.
     * Results are shaped like search hits, so adding one uses the same path.
     *
     * @param platforms our platform codes to restrict the feed to; omitted or
     *                  empty means no restriction
     */
    @GetMapping("/discover")
    public PageDto<GameSearchResultDto> discover(
            @RequestParam String feed,
            @RequestParam(required = false) List<String> platforms,
            @RequestParam(required = false) Integer page) {
        // An absent parameter binds to null; the service only ever sees a list.
        return gameService.discover(feed, platforms == null ? List.of() : platforms, page);
    }

    /**
     * Time-to-beat for a picked game; its own call so search stays one request.
     * A record rather than a Map because IGDB may have no figure (null).
     */
    @GetMapping("/time-to-beat/{igdbId}")
    public TimeToBeatDto timeToBeat(@PathVariable int igdbId) {
        return new TimeToBeatDto(gameService.timeToBeat(igdbId));
    }

    public record TimeToBeatDto(Integer hoursToBeat) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GameDto create(@RequestBody @Valid GameRequest request) {
        return gameService.create(request);
    }

    @PutMapping("/{id}")
    public GameDto update(@PathVariable Long id, @RequestBody @Valid GameRequest request) {
        return gameService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        gameService.delete(id);
    }
}
