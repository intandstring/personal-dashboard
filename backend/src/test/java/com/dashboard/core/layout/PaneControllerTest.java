package com.dashboard.core.layout;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PaneController.class)
class PaneControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaneService paneService;

    @Test
    void listReturnsPanes() throws Exception {
        when(paneService.list()).thenReturn(List.of(new PaneDto(1L, "Dashboard", 0)));

        mockMvc.perform(get("/api/panes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Dashboard"));
    }

    @Test
    void createReturns201() throws Exception {
        when(paneService.create(any())).thenReturn(new PaneDto(2L, "Fitness", 1));

        mockMvc.perform(post("/api/panes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Fitness\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.name").value("Fitness"));
    }

    @Test
    void createRejectsBlankName() throws Exception {
        mockMvc.perform(post("/api/panes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void renameReturnsUpdated() throws Exception {
        when(paneService.rename(eq(1L), any())).thenReturn(new PaneDto(1L, "Daily", 0));

        mockMvc.perform(put("/api/panes/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Daily\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Daily"));
    }

    @Test
    void reorderReturnsReorderedList() throws Exception {
        when(paneService.reorder(List.of(2L, 1L)))
                .thenReturn(List.of(new PaneDto(2L, "Fitness", 0), new PaneDto(1L, "Dashboard", 1)));

        mockMvc.perform(put("/api/panes/reorder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderedIds\":[2,1]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].sortOrder").value(0))
                .andExpect(jsonPath("$[1].id").value(1));
    }

    @Test
    void reorderRejectsEmptyList() throws Exception {
        mockMvc.perform(put("/api/panes/reorder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderedIds\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/panes/2"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteLastPaneReturns400() throws Exception {
        Mockito.doThrow(new BadRequestException("A dashboard needs at least one pane"))
                .when(paneService).delete(eq(1L));

        mockMvc.perform(delete("/api/panes/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A dashboard needs at least one pane"));
    }

    @Test
    void deleteMissingPaneReturns404() throws Exception {
        Mockito.doThrow(new NotFoundException("Pane 99 not found"))
                .when(paneService).delete(eq(99L));

        mockMvc.perform(delete("/api/panes/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Pane 99 not found"));
    }
}
