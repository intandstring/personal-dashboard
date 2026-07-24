package com.dashboard.modules.fitness;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dashboard.core.error.NotFoundException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WorkoutController.class)
class WorkoutControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WorkoutService workoutService;

    private final WorkoutDto sample = new WorkoutDto(
            1L, LocalDate.of(2026, 7, 18), "run", 42, java.time.LocalTime.of(7, 30),
            5.0, "easy pace", Instant.now());

    @Test
    void listReturnsWorkoutsInRange() throws Exception {
        when(workoutService.findInRange(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 31)))
                .thenReturn(List.of(sample));

        mockMvc.perform(get("/api/fitness/workouts?from=2026-07-01&to=2026-07-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("run"))
                .andExpect(jsonPath("$[0].durationMinutes").value(42))
                .andExpect(jsonPath("$[0].startTime").value("07:30:00"));
    }

    @Test
    void createAcceptsAStartTime() throws Exception {
        when(workoutService.create(any())).thenReturn(sample);

        mockMvc.perform(post("/api/fitness/workouts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"2026-07-18\",\"type\":\"run\","
                                + "\"durationMinutes\":42,\"startTime\":\"07:30\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startTime").value("07:30:00"));
    }

    @Test
    void createReturns201() throws Exception {
        when(workoutService.create(any())).thenReturn(sample);

        mockMvc.perform(post("/api/fitness/workouts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"2026-07-18\",\"type\":\"run\",\"durationMinutes\":42}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createAcceptsAmountAndReturnsIt() throws Exception {
        when(workoutService.create(any())).thenReturn(sample);

        mockMvc.perform(post("/api/fitness/workouts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"2026-07-18\",\"type\":\"run\",\"durationMinutes\":42,\"amount\":5.0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(5.0));
    }

    @Test
    void createRejectsNegativeAmount() throws Exception {
        mockMvc.perform(post("/api/fitness/workouts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"2026-07-18\",\"type\":\"walk\",\"durationMinutes\":30,\"amount\":-100}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").exists());
    }

    @Test
    void createRejectsMissingType() throws Exception {
        mockMvc.perform(post("/api/fitness/workouts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"2026-07-18\",\"durationMinutes\":42}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.type").exists());
    }

    @Test
    void deleteMissingWorkoutReturns404ErrorJson() throws Exception {
        Mockito.doThrow(new NotFoundException("Workout 99 not found"))
                .when(workoutService).delete(eq(99L));

        mockMvc.perform(delete("/api/fitness/workouts/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Workout 99 not found"));
    }
}
