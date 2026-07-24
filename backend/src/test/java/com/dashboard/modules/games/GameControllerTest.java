package com.dashboard.modules.games;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotConfiguredException;
import com.dashboard.core.page.PageDto;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(GameController.class)
class GameControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GameService gameService;

    private final GameDto sample = new GameDto(
            1L, "Hades II", "PC", "PLAYING", null, 12.5, null, null, null, null, null, null,
            null, null, null);

    @Test
    void listFiltersByStatus() throws Exception {
        when(gameService.list("PLAYING")).thenReturn(List.of(sample));

        mockMvc.perform(get("/api/games?status=PLAYING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Hades II"))
                .andExpect(jsonPath("$[0].status").value("PLAYING"));
    }

    @Test
    void listRejectsUnknownStatus() throws Exception {
        when(gameService.list("NOPE"))
                .thenThrow(new BadRequestException("Unknown game status 'NOPE'"));

        mockMvc.perform(get("/api/games?status=NOPE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown game status 'NOPE'"));
    }

    @Test
    void createReturns201() throws Exception {
        when(gameService.create(any())).thenReturn(sample);

        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hades II\",\"status\":\"PLAYING\",\"hoursPlayed\":0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createAcceptsKnownPlatform() throws Exception {
        when(gameService.create(any())).thenReturn(sample);

        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Metroid Prime 4\",\"platform\":\"SWITCH_2\","
                                + "\"status\":\"BACKLOG\",\"hoursPlayed\":0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.platform").value("PC"));
    }

    @Test
    void createRejectsUnknownPlatform() throws Exception {
        when(gameService.create(any()))
                .thenThrow(new BadRequestException("Unknown game platform 'DREAMCAST'"));

        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Some Game\",\"platform\":\"DREAMCAST\","
                                + "\"status\":\"BACKLOG\",\"hoursPlayed\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown game platform 'DREAMCAST'"));
    }

    @Test
    void createRejectsBlankTitle() throws Exception {
        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"status\":\"BACKLOG\",\"hoursPlayed\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void searchReturnsMatchesWithResolvedPlatform() throws Exception {
        when(gameService.search("hollow")).thenReturn(List.of(new GameSearchResultDto(
                1905, "Hollow Knight", LocalDate.of(2017, 2, 24), "co1rgi", "PC",
                88.5, "Team Cherry")));

        mockMvc.perform(get("/api/games/search?query=hollow"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].igdbId").value(1905))
                .andExpect(jsonPath("$[0].name").value("Hollow Knight"))
                .andExpect(jsonPath("$[0].releasedAt").value("2017-02-24"))
                .andExpect(jsonPath("$[0].platformCode").value("PC"))
                .andExpect(jsonPath("$[0].igdbRating").value(88.5))
                .andExpect(jsonPath("$[0].developer").value("Team Cherry"));
    }

    /** A feed hit is shaped exactly like a search hit, so Add reuses one path. */
    @Test
    void discoverReturnsAFeed() throws Exception {
        when(gameService.discover(GameFeed.UPCOMING, List.of(), null)).thenReturn(new PageDto<>(List.of(new GameSearchResultDto(
                        305152, "Hollow Knight: Silksong", LocalDate.of(2027, 3, 1), "co2abc",
                        "SWITCH_2", null, "Team Cherry")), 1, 3));

        mockMvc.perform(get("/api/games/discover?feed=UPCOMING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].igdbId").value(305152))
                .andExpect(jsonPath("$.results[0].name").value("Hollow Knight: Silksong"))
                .andExpect(jsonPath("$.results[0].releasedAt").value("2027-03-01"))
                .andExpect(jsonPath("$.results[0].platformCode").value("SWITCH_2"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    /** Repeated ?platforms= params bind to a list and reach the service. */
    @Test
    void discoverPassesThePlatformFilterThrough() throws Exception {
        when(gameService.discover(GameFeed.UPCOMING, List.of("PS5", "SWITCH_2"), null))
                .thenReturn(new PageDto<>(List.of(), 1, 1));

        mockMvc.perform(get("/api/games/discover?feed=UPCOMING&platforms=PS5&platforms=SWITCH_2"))
                .andExpect(status().isOk());
    }

    @Test
    void discoverRejectsAnUnknownPlatform() throws Exception {
        when(gameService.discover(GameFeed.UPCOMING, List.of("DREAMCAST"), null))
                .thenThrow(new BadRequestException("Unknown game platform 'DREAMCAST'"));

        mockMvc.perform(get("/api/games/discover?feed=UPCOMING&platforms=DREAMCAST"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown game platform 'DREAMCAST'"));
    }

    @Test
    void discoverRejectsAnUnknownFeed() throws Exception {
        when(gameService.discover("NONSENSE", List.of(), null))
                .thenThrow(new BadRequestException("Unknown game feed 'NONSENSE'"));

        mockMvc.perform(get("/api/games/discover?feed=NONSENSE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown game feed 'NONSENSE'"));
    }

    @Test
    void discoverIsUnavailableWithoutCredentials() throws Exception {
        when(gameService.discover(GameFeed.POPULAR, List.of(), null)).thenThrow(new NotConfiguredException(
                "Game search needs IGDB credentials"));

        mockMvc.perform(get("/api/games/discover?feed=POPULAR"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Game search needs IGDB credentials"));
    }

    @Test
    void timeToBeatReturnsHours() throws Exception {
        when(gameService.timeToBeat(1905)).thenReturn(27);

        mockMvc.perform(get("/api/games/time-to-beat/1905"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hoursToBeat").value(27));
    }

    /** IGDB may have no figure; the field is simply absent, still a 200. */
    @Test
    void timeToBeatToleratesNoFigure() throws Exception {
        when(gameService.timeToBeat(1905)).thenReturn(null);

        mockMvc.perform(get("/api/games/time-to-beat/1905"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hoursToBeat").value(nullValue()));
    }

    /** No IGDB credentials is a deployment choice, not a failure: 503, not 500. */
    @Test
    void searchIsUnavailableWithoutCredentials() throws Exception {
        when(gameService.search("hollow")).thenThrow(new NotConfiguredException(
                "Game search needs IGDB credentials"));

        mockMvc.perform(get("/api/games/search?query=hollow"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Game search needs IGDB credentials"));
    }

    /** The end-date and start-date rules are data: the status rows carry them. */
    @Test
    void statusesExposeTheirDateRules() throws Exception {
        when(gameService.listStatuses()).thenReturn(List.of(
                new GameStatusDto("PLAYING", "Playing", null, false, true),
                new GameStatusDto("FINISHED", "Finished", "Finished", false, true),
                new GameStatusDto("BACKLOG", "Backlog", null, true, false)));

        mockMvc.perform(get("/api/games/statuses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].endDateLabel").doesNotExist())
                .andExpect(jsonPath("$[0].tracksStarted").value(true))
                .andExpect(jsonPath("$[1].endDateLabel").value("Finished"))
                .andExpect(jsonPath("$[2].tracksStarted").value(false));
    }

    @Test
    void createRejectsStartDateOnAStatusThatDoesNotTrackOne() throws Exception {
        when(gameService.create(any()))
                .thenThrow(new BadRequestException(
                        "A game with status 'Backlog' has no start date"));

        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hades II\",\"status\":\"BACKLOG\","
                                + "\"hoursPlayed\":0,\"startedAt\":\"2026-07-19\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("A game with status 'Backlog' has no start date"));
    }

    @Test
    void createRejectsEndDateOnAStatusWithoutOne() throws Exception {
        when(gameService.create(any()))
                .thenThrow(new BadRequestException(
                        "A game with status 'Backlog' cannot have an end date"));

        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hades II\",\"status\":\"BACKLOG\","
                                + "\"hoursPlayed\":0,\"endedAt\":\"2026-07-19\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("A game with status 'Backlog' cannot have an end date"));
    }
}
