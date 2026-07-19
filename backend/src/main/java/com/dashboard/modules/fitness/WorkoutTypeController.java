package com.dashboard.modules.fitness;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fitness/workout-types")
public class WorkoutTypeController {

    private final WorkoutService workoutService;

    public WorkoutTypeController(WorkoutService workoutService) {
        this.workoutService = workoutService;
    }

    @GetMapping
    public List<WorkoutTypeDto> list() {
        return workoutService.listTypes();
    }
}
