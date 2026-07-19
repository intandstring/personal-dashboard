package com.dashboard.modules.goals;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import com.dashboard.core.lookup.LookupDto;
import com.dashboard.modules.goals.GoalSubtaskRepository.GoalSubtaskCount;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GoalService {

    private final GoalRepository goalRepository;
    private final GoalProgressRepository progressRepository;
    private final GoalStatusRepository statusRepository;
    private final GoalSubtaskRepository subtaskRepository;

    public GoalService(GoalRepository goalRepository,
                       GoalProgressRepository progressRepository,
                       GoalStatusRepository statusRepository,
                       GoalSubtaskRepository subtaskRepository) {
        this.goalRepository = goalRepository;
        this.progressRepository = progressRepository;
        this.statusRepository = statusRepository;
        this.subtaskRepository = subtaskRepository;
    }

    @Transactional(readOnly = true)
    public List<GoalDto> list() {
        Map<Long, GoalSubtaskCount> counts = subtaskRepository.countsByGoal().stream()
                .collect(Collectors.toMap(GoalSubtaskCount::getGoalId, Function.identity()));
        return goalRepository.findAll().stream()
                .map(goal -> {
                    GoalSubtaskCount c = counts.get(goal.getId());
                    return c == null
                            ? GoalDto.from(goal, 0, 0)
                            : GoalDto.from(goal, c.getTotal(), c.getDone());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LookupDto> listStatuses() {
        return statusRepository.findAllByOrderBySortOrderAsc().stream()
                .map(s -> new LookupDto(s.getCode(), s.getLabel(), null, s.isDefault()))
                .toList();
    }

    private void requireKnownStatus(String status) {
        if (!statusRepository.existsById(status)) {
            throw new BadRequestException("Unknown goal status '%s'".formatted(status));
        }
    }

    @Transactional
    public GoalDto create(GoalRequest request) {
        requireKnownStatus(request.status());
        Goal goal = new Goal(
                request.title(), request.description(), request.targetValue(), request.currentValue(),
                request.unit(), request.deadline(), request.status());
        return GoalDto.from(goalRepository.save(goal), 0, 0);
    }

    @Transactional
    public GoalDto update(Long id, GoalRequest request) {
        requireKnownStatus(request.status());
        Goal goal = findGoal(id);
        goal.update(
                request.title(), request.description(), request.targetValue(), request.currentValue(),
                request.unit(), request.deadline(), request.status());
        // A new target rescales derived progress, so recompute before returning.
        return recalculateAndDescribe(goal);
    }

    @Transactional
    public void delete(Long id) {
        if (!goalRepository.existsById(id)) {
            throw new NotFoundException("Goal %d not found".formatted(id));
        }
        goalRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<GoalProgressDto> progressHistory(Long goalId) {
        findGoal(goalId);
        return progressRepository.findByGoalIdOrderByLoggedAtAsc(goalId).stream()
                .map(GoalProgressDto::from)
                .toList();
    }

    /** Logs a measurement; the goal's current value becomes the logged value. */
    @Transactional
    public GoalProgressDto logProgress(Long goalId, GoalProgressRequest request) {
        Goal goal = findGoal(goalId);
        if (subtaskRepository.countByGoalId(goalId) > 0) {
            throw new BadRequestException(
                    "Goal %d tracks progress through its subtasks; tick those off instead"
                            .formatted(goalId));
        }
        GoalProgress progress = progressRepository.save(
                new GoalProgress(goal, request.value(), request.note()));
        goal.recordProgress(request.value());
        return GoalProgressDto.from(progress);
    }

    // --- subtasks ---

    @Transactional(readOnly = true)
    public List<GoalSubtaskDto> listSubtasks(Long goalId) {
        findGoal(goalId);
        return subtaskRepository.findByGoalIdOrderBySortOrderAscIdAsc(goalId).stream()
                .map(GoalSubtaskDto::from)
                .toList();
    }

    @Transactional
    public GoalSubtaskDto addSubtask(Long goalId, GoalSubtaskRequest request) {
        Goal goal = findGoal(goalId);
        Integer highest = subtaskRepository.maxSortOrder(goalId);
        GoalSubtask subtask = subtaskRepository.save(
                new GoalSubtask(goal, request.title(), request.done(),
                        highest == null ? 0 : highest + 1));
        recalculate(goal);
        return GoalSubtaskDto.from(subtask);
    }

    @Transactional
    public GoalSubtaskDto updateSubtask(Long goalId, Long subtaskId, GoalSubtaskRequest request) {
        GoalSubtask subtask = findSubtask(goalId, subtaskId);
        subtask.update(request.title(), request.done());
        recalculate(subtask.getGoal());
        return GoalSubtaskDto.from(subtask);
    }

    @Transactional
    public void deleteSubtask(Long goalId, Long subtaskId) {
        GoalSubtask subtask = findSubtask(goalId, subtaskId);
        Goal goal = subtask.getGoal();
        subtaskRepository.delete(subtask);
        subtaskRepository.flush();
        recalculate(goal);
    }

    /**
     * Re-derives the parent's current value from its checklist. Deleting the
     * last subtask leaves the value where it stood — the goal simply goes back
     * to being manually tracked.
     */
    private void recalculate(Goal goal) {
        long total = subtaskRepository.countByGoalId(goal.getId());
        goal.recalculateFrom(total, subtaskRepository.countByGoalIdAndDoneTrue(goal.getId()));
    }

    private GoalDto recalculateAndDescribe(Goal goal) {
        recalculate(goal);
        return GoalDto.from(goal,
                subtaskRepository.countByGoalId(goal.getId()),
                subtaskRepository.countByGoalIdAndDoneTrue(goal.getId()));
    }

    private Goal findGoal(Long id) {
        return goalRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Goal %d not found".formatted(id)));
    }

    /** Guards against reaching a subtask through the wrong goal's URL. */
    private GoalSubtask findSubtask(Long goalId, Long subtaskId) {
        GoalSubtask subtask = subtaskRepository.findById(subtaskId)
                .orElseThrow(() -> new NotFoundException("Subtask %d not found".formatted(subtaskId)));
        if (!subtask.getGoal().getId().equals(goalId)) {
            throw new NotFoundException(
                    "Subtask %d does not belong to goal %d".formatted(subtaskId, goalId));
        }
        return subtask;
    }
}
