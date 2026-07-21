package com.dashboard.core.layout;

public record PaneDto(Long id, String name, int sortOrder) {

    static PaneDto from(DashboardPane pane) {
        return new PaneDto(pane.getId(), pane.getName(), pane.getSortOrder());
    }
}
