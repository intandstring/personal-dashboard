package com.dashboard.modules.journal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

@WebMvcTest(JournalController.class)
class JournalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JournalService journalService;

    private final JournalEntryDto sample = new JournalEntryDto(
            1L, "Shipped the **journal** widget.", Instant.parse("2026-07-20T09:15:00Z"), null);

    @Test
    void listReturnsEntries() throws Exception {
        when(journalService.list(50)).thenReturn(List.of(sample));

        mockMvc.perform(get("/api/journal/entries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].body").value("Shipped the **journal** widget."))
                .andExpect(jsonPath("$[0].updatedAt").doesNotExist());
    }

    @Test
    void createReturns201() throws Exception {
        when(journalService.create(any())).thenReturn(sample);

        mockMvc.perform(post("/api/journal/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Shipped the **journal** widget.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    /** Markdown is stored verbatim — the API must not touch the source. */
    @Test
    void markdownSourceSurvivesRoundTrip() throws Exception {
        String markdown = "# Heading\\n\\n- [ ] task\\n- **bold** & `code`";
        JournalEntryDto entry = new JournalEntryDto(
                2L, markdown.replace("\\n", "\n"), Instant.now(), null);
        when(journalService.create(any())).thenReturn(entry);

        mockMvc.perform(post("/api/journal/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"" + markdown + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.body").value("# Heading\n\n- [ ] task\n- **bold** & `code`"));
    }

    @Test
    void createRejectsBlankBody() throws Exception {
        mockMvc.perform(post("/api/journal/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.body").exists());
    }

    @Test
    void updateMissingEntryReturns404ErrorJson() throws Exception {
        when(journalService.update(eq(99L), any()))
                .thenThrow(new NotFoundException("Journal entry 99 not found"));

        mockMvc.perform(put("/api/journal/entries/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"edited\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Journal entry 99 not found"));
    }

    @Test
    void deleteMissingEntryReturns404() throws Exception {
        Mockito.doThrow(new NotFoundException("Journal entry 99 not found"))
                .when(journalService).delete(eq(99L));

        mockMvc.perform(delete("/api/journal/entries/99"))
                .andExpect(status().isNotFound());
    }
}
