package com.dashboard.modules.planner;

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
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PlannerController.class)
class PlannerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlannerService plannerService;

    private final PlannerEventDto sample = new PlannerEventDto(
            1L, "Dentist", "HEALTH", LocalDate.of(2026, 7, 20), null,
            LocalTime.of(9, 0), LocalTime.of(10, 30), null);

    @Test
    void listReturnsEventsInRange() throws Exception {
        when(plannerService.find(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 31)))
                .thenReturn(List.of(sample));

        mockMvc.perform(get("/api/planner/events?from=2026-07-01&to=2026-07-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Dentist"))
                .andExpect(jsonPath("$[0].startTime").value("09:00:00"));
    }

    /** No bounds is the Schedule widget's whole-calendar read, not a 400. */
    @Test
    void listWithoutBoundsReturnsEverything() throws Exception {
        when(plannerService.find(null, null)).thenReturn(List.of(sample));

        mockMvc.perform(get("/api/planner/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Dentist"));
    }

    @Test
    void listRejectsHalfARange() throws Exception {
        when(plannerService.find(LocalDate.of(2026, 7, 1), null))
                .thenThrow(new BadRequestException("'from' and 'to' must be given together"));

        mockMvc.perform(get("/api/planner/events?from=2026-07-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("'from' and 'to' must be given together"));
    }

    @Test
    void categoriesExposeColor() throws Exception {
        when(plannerService.listCategories()).thenReturn(List.of(
                new PlannerCategoryDto("PERSONAL", "Personal", "blue", true)));

        mockMvc.perform(get("/api/planner/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].color").value("blue"))
                .andExpect(jsonPath("$[0].isDefault").value(true));
    }

    @Test
    void createReturns201() throws Exception {
        when(plannerService.create(any())).thenReturn(sample);

        mockMvc.perform(post("/api/planner/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Dentist\",\"category\":\"HEALTH\","
                                + "\"date\":\"2026-07-20\",\"startTime\":\"09:00\",\"endTime\":\"10:30\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createRejectsBlankTitle() throws Exception {
        mockMvc.perform(post("/api/planner/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"  \",\"category\":\"HEALTH\",\"date\":\"2026-07-20\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void createRejectsUnknownCategory() throws Exception {
        when(plannerService.create(any()))
                .thenThrow(new BadRequestException("Unknown planner category 'MEETING'"));

        mockMvc.perform(post("/api/planner/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Standup\",\"category\":\"MEETING\",\"date\":\"2026-07-20\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown planner category 'MEETING'"));
    }

    @Test
    void deleteMissingEventReturns404() throws Exception {
        Mockito.doThrow(new NotFoundException("Planner event 99 not found"))
                .when(plannerService).delete(eq(99L));

        mockMvc.perform(delete("/api/planner/events/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Planner event 99 not found"));
    }
}
