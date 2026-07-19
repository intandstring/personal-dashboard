package com.dashboard.modules.goals;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dashboard.core.error.BadRequestException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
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
            1L, "Read 24 books", null, 24, 7, "books", null, "ACTIVE", 0, 0);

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
    void subtasksAreListedForAGoal() throws Exception {
        when(goalService.listSubtasks(1L)).thenReturn(List.of(
                new GoalSubtaskDto(9L, 1L, "Pick a book", true, 0),
                new GoalSubtaskDto(10L, 1L, "Read it", false, 1)));

        mockMvc.perform(get("/api/goals/1/subtasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Pick a book"))
                .andExpect(jsonPath("$[0].done").value(true))
                .andExpect(jsonPath("$[1].done").value(false));
    }

    @Test
    void addSubtaskReturns201() throws Exception {
        when(goalService.addSubtask(eq(1L), any()))
                .thenReturn(new GoalSubtaskDto(11L, 1L, "Pick a book", false, 0));

        mockMvc.perform(post("/api/goals/1/subtasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Pick a book\",\"done\":false}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Pick a book"))
                .andExpect(jsonPath("$.goalId").value(1));
    }

    @Test
    void addSubtaskRejectsBlankTitle() throws Exception {
        mockMvc.perform(post("/api/goals/1/subtasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"  \",\"done\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    /** Progress on a checklist-tracked goal must come from its subtasks. */
    @Test
    void logProgressRejectedWhenGoalHasSubtasks() throws Exception {
        when(goalService.logProgress(eq(1L), any()))
                .thenThrow(new BadRequestException("Goal 1 tracks progress through its subtasks"));

        mockMvc.perform(post("/api/goals/1/progress")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Goal 1 tracks progress through its subtasks"));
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
