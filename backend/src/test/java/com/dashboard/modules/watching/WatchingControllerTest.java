package com.dashboard.modules.watching;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotConfiguredException;
import com.dashboard.core.error.NotFoundException;
import com.dashboard.core.page.PageDto;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WatchingController.class)
class WatchingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WatchingService watchingService;

    private final WatchItemDto series = new WatchItemDto(
            1L, "Severance", "TV", "WATCHING", 95396, "/abc.jpg", 2022, "Work-life balance.",
            null, 8.4, 2, 5, 2, Map.of(1, 9, 2, 10), null, null, null, null);

    @Test
    void listFiltersByStatus() throws Exception {
        when(watchingService.list("WATCHING")).thenReturn(List.of(series));

        mockMvc.perform(get("/api/watching?status=WATCHING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Severance"))
                .andExpect(jsonPath("$[0].mediaType").value("TV"))
                .andExpect(jsonPath("$[0].season").value(2))
                .andExpect(jsonPath("$[0].episode").value(5))
                .andExpect(jsonPath("$[0].tmdbRating").value(8.4))
                .andExpect(jsonPath("$[0].seasonEpisodeCounts.2").value(10));
    }

    @Test
    void createReturns201() throws Exception {
        when(watchingService.create(any())).thenReturn(series);

        mockMvc.perform(post("/api/watching")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Severance\",\"mediaType\":\"TV\","
                                + "\"status\":\"WATCHING\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createRejectsBlankTitle() throws Exception {
        mockMvc.perform(post("/api/watching")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"mediaType\":\"TV\",\"status\":\"WATCHING\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void createRejectsEpisodeProgressOnAFilm() throws Exception {
        when(watchingService.create(any()))
                .thenThrow(new BadRequestException("A film has no season or episode"));

        mockMvc.perform(post("/api/watching")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Dune\",\"mediaType\":\"MOVIE\","
                                + "\"status\":\"WATCHING\",\"season\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A film has no season or episode"));
    }

    @Test
    void deleteMissingReturns404() throws Exception {
        org.mockito.Mockito.doThrow(new NotFoundException("Watch item 99 not found"))
                .when(watchingService).delete(99L);

        mockMvc.perform(delete("/api/watching/99"))
                .andExpect(status().isNotFound());
    }

    /** The end-date rule is data: statuses that have one say what it's called. */
    @Test
    void statusesExposeTheirEndDateLabel() throws Exception {
        when(watchingService.listStatuses()).thenReturn(List.of(
                new WatchStatusDto("WATCHING", "Watching", null, false),
                new WatchStatusDto("FINISHED", "Finished", "Finished", false),
                new WatchStatusDto("WATCHLIST", "Watchlist", null, true)));

        mockMvc.perform(get("/api/watching/statuses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].endDateLabel").doesNotExist())
                .andExpect(jsonPath("$[1].endDateLabel").value("Finished"))
                .andExpect(jsonPath("$[2].isDefault").value(true));
    }

    @Test
    void searchReturnsFilmsAndSeries() throws Exception {
        when(watchingService.search("severance")).thenReturn(List.of(
                new MediaSearchResultDto(95396, "TV", "Severance", 2022, "/abc.jpg", "…", 8.4)));

        mockMvc.perform(get("/api/watching/search?query=severance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tmdbId").value(95396))
                .andExpect(jsonPath("$[0].mediaType").value("TV"))
                .andExpect(jsonPath("$[0].releaseYear").value(2022))
                .andExpect(jsonPath("$[0].voteAverage").value(8.4));
    }

    @Test
    void discoverReturnsAPageOfTitles() throws Exception {
        when(watchingService.discover(WatchFeed.TRENDING, null, null))
                .thenReturn(new PageDto<>(List.of(new MediaSearchResultDto(
                        1, "MOVIE", "Dune", 2021, "/d.jpg", "…", 8.0)), 1, 5));

        mockMvc.perform(get("/api/watching/discover?feed=TRENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].title").value("Dune"))
                .andExpect(jsonPath("$.results[0].mediaType").value("MOVIE"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalPages").value(5));
    }

    /** Media type and page reach the service as given. */
    @Test
    void discoverPassesMediaTypeAndPageThrough() throws Exception {
        when(watchingService.discover(WatchFeed.TOP_RATED, "TV", 3))
                .thenReturn(new PageDto<>(List.of(), 3, 5));

        mockMvc.perform(get("/api/watching/discover?feed=TOP_RATED&mediaType=TV&page=3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(3));
    }

    /** Discovery needs a key just as search does: no key is a 503, not a 500. */
    @Test
    void discoverIsUnavailableWithoutAKey() throws Exception {
        when(watchingService.discover(WatchFeed.TRENDING, null, null))
                .thenThrow(new NotConfiguredException("Title search needs a TMDB API key"));

        mockMvc.perform(get("/api/watching/discover?feed=TRENDING"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void seasonsExposePerSeasonEpisodeCounts() throws Exception {
        when(watchingService.seriesInfo(95396))
                .thenReturn(new TmdbClient.SeriesInfo(2, Map.of(1, 9, 2, 10), true));

        mockMvc.perform(get("/api/watching/series/95396/seasons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSeasons").value(2))
                .andExpect(jsonPath("$.episodeCounts.1").value(9))
                .andExpect(jsonPath("$.episodeCounts.2").value(10));
    }

    @Test
    void providersListStreamingServices() throws Exception {
        when(watchingService.providers("TV", 95396))
                .thenReturn(List.of(new WatchProviderDto("Apple TV+", "/apple.jpg")));

        mockMvc.perform(get("/api/watching/TV/95396/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Apple TV+"))
                .andExpect(jsonPath("$[0].logoPath").value("/apple.jpg"));
    }

    /** No TMDB key is a deployment choice, not a failure: 503, not 500. */
    @Test
    void searchIsUnavailableWithoutAKey() throws Exception {
        when(watchingService.search("alien"))
                .thenThrow(new NotConfiguredException("Title search needs a TMDB API key"));

        mockMvc.perform(get("/api/watching/search?query=alien"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Title search needs a TMDB API key"));
    }
}
