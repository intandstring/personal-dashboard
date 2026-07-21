package com.dashboard.core.layout;

import com.dashboard.core.error.BadRequestException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LayoutService {

    private final DashboardLayoutRepository repository;
    private final DashboardPaneRepository paneRepository;

    public LayoutService(DashboardLayoutRepository repository,
            DashboardPaneRepository paneRepository) {
        this.repository = repository;
        this.paneRepository = paneRepository;
    }

    @Transactional(readOnly = true)
    public List<WidgetLayoutDto> getLayout() {
        return repository.findAll().stream().map(WidgetLayoutDto::from).toList();
    }

    @Transactional
    public List<WidgetLayoutDto> upsertLayout(List<WidgetLayoutDto> entries) {
        validatePanes(entries);
        for (WidgetLayoutDto dto : entries) {
            repository.findByWidgetKey(dto.widgetKey())
                    .ifPresentOrElse(
                            existing -> existing.update(
                                    dto.paneId(), dto.x(), dto.y(), dto.w(), dto.h(), dto.enabled()),
                            () -> repository.save(new DashboardLayoutEntry(
                                    dto.widgetKey(), dto.paneId(), dto.x(), dto.y(), dto.w(),
                                    dto.h(), dto.enabled())));
        }
        return getLayout();
    }

    /** Every referenced pane must exist, so a stale paneId is a clean 400 not a FK 500. */
    private void validatePanes(List<WidgetLayoutDto> entries) {
        Set<Long> paneIds = entries.stream()
                .map(WidgetLayoutDto::paneId)
                .collect(Collectors.toSet());
        for (Long paneId : paneIds) {
            if (!paneRepository.existsById(paneId)) {
                throw new BadRequestException("Unknown pane %d".formatted(paneId));
            }
        }
    }
}
