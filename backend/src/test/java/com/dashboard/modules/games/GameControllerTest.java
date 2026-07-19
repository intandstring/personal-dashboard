package com.dashboard.modules.games;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dashboard.core.error.BadRequestException;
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
            1L, "Hades II", "PC", "PLAYING", null, 12.5, null, null, null);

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

    /** The end-date rule is data: statuses that have one say what it's called. */
    @Test
    void statusesExposeTheirEndDateLabel() throws Exception {
        when(gameService.listStatuses()).thenReturn(List.of(
                new GameStatusDto("PLAYING", "Playing", null, false),
                new GameStatusDto("FINISHED", "Finished", "Finished", false),
                new GameStatusDto("DROPPED", "Dropped", "Dropped", false)));

        mockMvc.perform(get("/api/games/statuses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].endDateLabel").doesNotExist())
                .andExpect(jsonPath("$[1].endDateLabel").value("Finished"))
                .andExpect(jsonPath("$[2].endDateLabel").value("Dropped"));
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
