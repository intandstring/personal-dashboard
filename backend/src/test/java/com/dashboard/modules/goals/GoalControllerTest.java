package com.dashboard.modules.goals;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(GoalController.class)
class GoalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GoalService goalService;

    private final GoalDto sample = new GoalDto(
            1L, "Read 24 books", null, 24, 7, "books", null, GoalStatus.ACTIVE);

    @Test
    void listReturnsGoals() throws Exception {
        when(goalService.list()).thenReturn(List.of(sample));

        mockMvc.perform(get("/api/goals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Read 24 books"))
                .andExpect(jsonPath("$[0].currentValue").value(7.0));
    }

    @Test
    void logProgressReturns201() throws Exception {
        when(goalService.logProgress(eq(1L), any()))
                .thenReturn(new GoalProgressDto(5L, 1L, 10, Instant.now(), "note"));

        mockMvc.perform(post("/api/goals/1/progress")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":10,\"note\":\"note\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.value").value(10.0))
                .andExpect(jsonPath("$.goalId").value(1));
    }

    @Test
    void createRejectsNonPositiveTarget() throws Exception {
        mockMvc.perform(post("/api/goals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\",\"targetValue\":0,\"currentValue\":0,\"status\":\"ACTIVE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.targetValue").exists());
    }
}
