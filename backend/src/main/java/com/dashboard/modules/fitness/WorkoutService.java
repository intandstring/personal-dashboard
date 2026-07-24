package com.dashboard.modules.fitness;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkoutService {

    private final WorkoutRepository repository;
    private final WorkoutTypeRepository typeRepository;

    public WorkoutService(WorkoutRepository repository, WorkoutTypeRepository typeRepository) {
        this.repository = repository;
        this.typeRepository = typeRepository;
    }

    @Transactional(readOnly = true)
    public List<WorkoutTypeDto> listTypes() {
        return typeRepository.findAllByOrderBySortOrderAsc().stream()
                .map(WorkoutTypeDto::from)
                .toList();
    }

    private void requireKnownType(String type) {
        if (!typeRepository.existsById(type)) {
            throw new BadRequestException("Unknown workout type '%s'".formatted(type));
        }
    }

    @Transactional(readOnly = true)
    public List<WorkoutDto> findInRange(LocalDate from, LocalDate to) {
        return repository.findByDateBetweenOrderByDateAsc(from, to).stream()
                .map(WorkoutDto::from)
                .toList();
    }

    @Transactional
    public WorkoutDto create(WorkoutRequest request) {
        requireKnownType(request.type());
        Workout workout = new Workout(
                request.date(), request.type(), request.durationMinutes(), request.startTime(),
                request.amount(), request.notes());
        return WorkoutDto.from(repository.save(workout));
    }

    @Transactional
    public WorkoutDto update(Long id, WorkoutRequest request) {
        requireKnownType(request.type());
        Workout workout = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Workout %d not found".formatted(id)));
        workout.update(request.date(), request.type(), request.durationMinutes(), request.startTime(),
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
