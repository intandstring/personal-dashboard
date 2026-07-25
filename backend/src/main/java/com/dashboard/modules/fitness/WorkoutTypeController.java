package com.dashboard.modules.fitness;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fitness/workout-types")
@RequiredArgsConstructor
public class WorkoutTypeController {

    private final WorkoutService workoutService;

    @GetMapping
    public List<WorkoutTypeDto> list() {
        return workoutService.listTypes();
    }
}
