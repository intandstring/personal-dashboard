package com.dashboard.core.layout;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LayoutService {

    private final DashboardLayoutRepository repository;

    public LayoutService(DashboardLayoutRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<WidgetLayoutDto> getLayout() {
        return repository.findAll().stream().map(WidgetLayoutDto::from).toList();
    }

    @Transactional
    public List<WidgetLayoutDto> upsertLayout(List<WidgetLayoutDto> entries) {
        for (WidgetLayoutDto dto : entries) {
            repository.findByWidgetKey(dto.widgetKey())
                    .ifPresentOrElse(
                            existing -> existing.update(dto.x(), dto.y(), dto.w(), dto.h(), dto.enabled()),
                            () -> repository.save(new DashboardLayoutEntry(
                                    dto.widgetKey(), dto.x(), dto.y(), dto.w(), dto.h(), dto.enabled())));
        }
        return getLayout();
    }
}
