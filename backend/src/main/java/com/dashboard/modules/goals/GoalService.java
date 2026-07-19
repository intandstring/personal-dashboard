package com.dashboard.modules.goals;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import com.dashboard.core.lookup.LookupDto;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GoalService {

    private final GoalRepository goalRepository;
    private final GoalProgressRepository progressRepository;
    private final GoalStatusRepository statusRepository;

    public GoalService(GoalRepository goalRepository,
                       GoalProgressRepository progressRepository,
                       GoalStatusRepository statusRepository) {
        this.goalRepository = goalRepository;
        this.progressRepository = progressRepository;
        this.statusRepository = statusRepository;
    }

    @Transactional(readOnly = true)
    public List<GoalDto> list() {
        return goalRepository.findAll().stream().map(GoalDto::from).toList();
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
        return GoalDto.from(goalRepository.save(goal));
    }

    @Transactional
    public GoalDto update(Long id, GoalRequest request) {
        requireKnownStatus(request.status());
        Goal goal = findGoal(id);
        goal.update(
                request.title(), request.description(), request.targetValue(), request.currentValue(),
                request.unit(), request.deadline(), request.status());
        return GoalDto.from(goal);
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
        GoalProgress progress = progressRepository.save(
                new GoalProgress(goal, request.value(), request.note()));
        goal.recordProgress(request.value());
        return GoalProgressDto.from(progress);
    }

    private Goal findGoal(Long id) {
        return goalRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Goal %d not found".formatted(id)));
    }
}
