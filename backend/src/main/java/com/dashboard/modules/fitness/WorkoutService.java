package com.dashboard.modules.fitness;

import com.dashboard.core.error.NotFoundException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkoutService {

    private final WorkoutRepository repository;

    public WorkoutService(WorkoutRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<WorkoutDto> findInRange(LocalDate from, LocalDate to) {
        return repository.findByDateBetweenOrderByDateAsc(from, to).stream()
                .map(WorkoutDto::from)
                .toList();
    }

    @Transactional
    public WorkoutDto create(WorkoutRequest request) {
        Workout workout = new Workout(
                request.date(), request.type(), request.durationMinutes(),
                request.amount(), request.notes());
        return WorkoutDto.from(repository.save(workout));
    }

    @Transactional
    public WorkoutDto update(Long id, WorkoutRequest request) {
        Workout workout = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Workout %d not found".formatted(id)));
        workout.update(request.date(), request.type(), request.durationMinutes(),
                request.amount(), request.notes());
        return WorkoutDto.from(workout);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Workout %d not found".formatted(id));
        }
        repository.deleteById(id);
    }
}
