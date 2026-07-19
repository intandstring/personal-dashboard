package com.dashboard.modules.goals;

import com.dashboard.core.lookup.LookupDto;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping("/statuses")
    public List<LookupDto> statuses() {
        return goalService.listStatuses();
    }

    @GetMapping
    public List<GoalDto> list() {
        return goalService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GoalDto create(@RequestBody @Valid GoalRequest request) {
        return goalService.create(request);
    }

    @PutMapping("/{id}")
    public GoalDto update(@PathVariable Long id, @RequestBody @Valid GoalRequest request) {
        return goalService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        goalService.delete(id);
    }

    @GetMapping("/{id}/progress")
    public List<GoalProgressDto> progressHistory(@PathVariable Long id) {
        return goalService.progressHistory(id);
    }

    @PostMapping("/{id}/progress")
    @ResponseStatus(HttpStatus.CREATED)
    public GoalProgressDto logProgress(
            @PathVariable Long id, @RequestBody @Valid GoalProgressRequest request) {
        return goalService.logProgress(id, request);
    }

    @GetMapping("/{id}/subtasks")
    public List<GoalSubtaskDto> subtasks(@PathVariable Long id) {
        return goalService.listSubtasks(id);
    }

    @PostMapping("/{id}/subtasks")
    @ResponseStatus(HttpStatus.CREATED)
    public GoalSubtaskDto addSubtask(
            @PathVariable Long id, @RequestBody @Valid GoalSubtaskRequest request) {
        return goalService.addSubtask(id, request);
    }

    @PutMapping("/{id}/subtasks/{subtaskId}")
    public GoalSubtaskDto updateSubtask(
            @PathVariable Long id,
            @PathVariable Long subtaskId,
            @RequestBody @Valid GoalSubtaskRequest request) {
        return goalService.updateSubtask(id, subtaskId, request);
    }

    @DeleteMapping("/{id}/subtasks/{subtaskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubtask(@PathVariable Long id, @PathVariable Long subtaskId) {
        goalService.deleteSubtask(id, subtaskId);
    }
}
