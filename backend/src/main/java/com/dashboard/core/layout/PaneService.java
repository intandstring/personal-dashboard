package com.dashboard.core.layout;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaneService {

    private final DashboardPaneRepository repository;

    public PaneService(DashboardPaneRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<PaneDto> list() {
        return repository.findAllByOrderBySortOrderAscIdAsc().stream().map(PaneDto::from).toList();
    }

    @Transactional
    public PaneDto create(PaneRequest request) {
        Integer max = repository.maxSortOrder();
        DashboardPane pane = new DashboardPane(request.name().trim(), max == null ? 0 : max + 1);
        return PaneDto.from(repository.save(pane));
    }

    @Transactional
    public PaneDto rename(Long id, PaneRequest request) {
        DashboardPane pane = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Pane %d not found".formatted(id)));
        pane.update(request.name().trim());
        return PaneDto.from(pane);
    }

    @Transactional
    public List<PaneDto> reorder(List<Long> orderedIds) {
        List<DashboardPane> panes = repository.findAll();
        // The client always sends the full set, so a mismatch means its view is
        // stale — reject it whole rather than leave the order half-applied.
        Set<Long> requested = new HashSet<>(orderedIds);
        if (requested.size() != orderedIds.size()) {
            throw new BadRequestException("A pane is listed more than once");
        }
        Set<Long> existing = panes.stream().map(DashboardPane::getId).collect(Collectors.toSet());
        if (!existing.equals(requested)) {
            throw new BadRequestException("Reorder must list every pane exactly once");
        }
        Map<Long, DashboardPane> byId =
                panes.stream().collect(Collectors.toMap(DashboardPane::getId, Function.identity()));
        for (int i = 0; i < orderedIds.size(); i++) {
            byId.get(orderedIds.get(i)).moveTo(i);
        }
        return list();
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Pane %d not found".formatted(id));
        }
        // A dashboard must keep at least one pane so widgets always have a home.
        if (repository.count() <= 1) {
            throw new BadRequestException("A dashboard needs at least one pane");
        }
        // The dashboard_layout FK cascades, so this pane's widget rows go with it
        // and those widgets return to the Add-widget pool.
        repository.deleteById(id);
    }
}
