package com.dashboard.modules.journal;

import com.dashboard.core.error.NotFoundException;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JournalService {

    /** Ceiling on a page of entries, so the list can never grow unbounded. */
    static final int MAX_LIMIT = 200;

    private final JournalEntryRepository repository;

    public JournalService(JournalEntryRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<JournalEntryDto> list(int limit) {
        int capped = Math.clamp(limit, 1, MAX_LIMIT);
        return repository.findAllByOrderByCreatedAtDesc(Limit.of(capped)).stream()
                .map(JournalEntryDto::from)
                .toList();
    }

    @Transactional
    public JournalEntryDto create(JournalEntryRequest request) {
        return JournalEntryDto.from(repository.save(new JournalEntry(request.body())));
    }

    @Transactional
    public JournalEntryDto update(Long id, JournalEntryRequest request) {
        JournalEntry entry = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Journal entry %d not found".formatted(id)));
        entry.update(request.body());
        return JournalEntryDto.from(entry);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Journal entry %d not found".formatted(id));
        }
        repository.deleteById(id);
    }
}
