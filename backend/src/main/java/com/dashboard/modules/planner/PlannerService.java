package com.dashboard.modules.planner;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlannerService {

    private final PlannerEventRepository repository;
    private final PlannerCategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<PlannerCategoryDto> listCategories() {
        return categoryRepository.findAllByOrderBySortOrderAsc().stream()
                .map(PlannerCategoryDto::from)
                .toList();
    }

    /**
     * The calendar asks for a month; the Schedule widget asks for everything by
     * omitting both bounds. Half a range is a caller bug, not an open end.
     */
    @Transactional(readOnly = true)
    public List<PlannerEventDto> find(LocalDate from, LocalDate to) {
        if ((from == null) != (to == null)) {
            throw new BadRequestException("'from' and 'to' must be given together");
        }
        var events = from == null
                ? repository.findAllOrdered()
                : repository.findInRange(from, to);
        return events.stream().map(PlannerEventDto::from).toList();
    }

    @Transactional
    public PlannerEventDto create(PlannerEventRequest request) {
        validate(request);
        PlannerEvent event = new PlannerEvent(
                request.title(), request.category(), request.date(), request.endDate(),
                request.startTime(), request.endTime(), request.notes());
        return PlannerEventDto.from(repository.save(event));
    }

    @Transactional
    public PlannerEventDto update(Long id, PlannerEventRequest request) {
        validate(request);
        PlannerEvent event = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Planner event %d not found".formatted(id)));
        event.update(request.title(), request.category(), request.date(), request.endDate(),
                request.startTime(), request.endTime(), request.notes());
        return PlannerEventDto.from(event);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Planner event %d not found".formatted(id));
        }
        repository.deleteById(id);
    }

    private void validate(PlannerEventRequest request) {
        if (!categoryRepository.existsById(request.category())) {
            throw new BadRequestException(
                    "Unknown planner category '%s'".formatted(request.category()));
        }
        if (request.endTime() != null && request.startTime() == null) {
            throw new BadRequestException("An end time needs a start time");
        }
        if (request.endTime() != null && !request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("End time must be after the start time");
        }
        if (request.endDate() != null) {
            // A clock time across several days is ambiguous, so only all-day
            // events span; and the span can't run backwards.
            if (request.startTime() != null) {
                throw new BadRequestException("A timed event can't span multiple days");
            }
            if (request.endDate().isBefore(request.date())) {
                throw new BadRequestException("The end date can't be before the start date");
            }
        }
    }
}
