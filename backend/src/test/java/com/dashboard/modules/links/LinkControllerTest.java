package com.dashboard.modules.links;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(LinkController.class)
class LinkControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LinkService linkService;

    private final LinkDto sample = new LinkDto(
            1L, "Base UI docs", "https://base-ui.com", "Component primitives",
            Instant.parse("2026-07-22T10:00:00Z"),
            List.of(new TagDto(3L, "design", "blue")));

    @Test
    void listReturnsLinksWithTags() throws Exception {
        when(linkService.list()).thenReturn(List.of(sample));

        mockMvc.perform(get("/api/links"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Base UI docs"))
                .andExpect(jsonPath("$[0].url").value("https://base-ui.com"))
                .andExpect(jsonPath("$[0].tags[0].name").value("design"))
                .andExpect(jsonPath("$[0].tags[0].color").value("blue"));
    }

    @Test
    void createReturns201() throws Exception {
        when(linkService.create(any())).thenReturn(sample);

        mockMvc.perform(post("/api/links")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Base UI docs\",\"url\":\"base-ui.com\","
                                + "\"description\":null,\"tags\":[\"design\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createRejectsBlankName() throws Exception {
        mockMvc.perform(post("/api/links")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  \",\"url\":\"example.com\",\"tags\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void createRejectsBlankUrl() throws Exception {
        mockMvc.perform(post("/api/links")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Docs\",\"url\":\"\",\"tags\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.url").exists());
    }

    @Test
    void createRejectsNonWebUrl() throws Exception {
        when(linkService.create(any()))
                .thenThrow(new BadRequestException("That doesn't look like a web link"));

        mockMvc.perform(post("/api/links")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bad\",\"url\":\"javascript:alert(1)\",\"tags\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("That doesn't look like a web link"));
    }

    @Test
    void deleteMissingLinkReturns404() throws Exception {
        Mockito.doThrow(new NotFoundException("Link 99 not found"))
                .when(linkService).delete(eq(99L));

        mockMvc.perform(delete("/api/links/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Link 99 not found"));
    }
}
