package com.dashboard.modules.budget;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BudgetService {

    private final BudgetEntryRepository repository;
    private final BudgetCategoryRepository categoryRepository;

    public BudgetService(BudgetEntryRepository repository,
                         BudgetCategoryRepository categoryRepository) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<BudgetCategoryDto> listCategories() {
        return categoryRepository.findAllByOrderBySortOrderAsc().stream()
                .map(BudgetCategoryDto::from)
                .toList();
    }

    private void requireKnownCategory(String category) {
        if (!categoryRepository.existsById(category)) {
            throw new BadRequestException("Unknown budget category '%s'".formatted(category));
        }
    }

    @Transactional(readOnly = true)
    public List<BudgetEntryDto> findInRange(LocalDate from, LocalDate to) {
        return repository.findByDateBetweenOrderByDateDescIdDesc(from, to).stream()
                .map(BudgetEntryDto::from)
                .toList();
    }

    @Transactional
    public BudgetEntryDto create(BudgetEntryRequest request) {
        requireKnownCategory(request.category());
        BudgetEntry entry = new BudgetEntry(
                request.category(), request.amount(), request.date(), request.note());
        return BudgetEntryDto.from(repository.save(entry));
    }

    @Transactional
    public BudgetEntryDto update(Long id, BudgetEntryRequest request) {
        requireKnownCategory(request.category());
        BudgetEntry entry = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Budget entry %d not found".formatted(id)));
        entry.update(request.category(), request.amount(), request.date(), request.note());
        return BudgetEntryDto.from(entry);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Budget entry %d not found".formatted(id));
        }
        repository.deleteById(id);
    }
}
