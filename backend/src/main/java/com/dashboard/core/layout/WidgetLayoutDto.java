package com.dashboard.core.layout;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WidgetLayoutDto(
        @NotBlank @Size(max = 64) String widgetKey,
        @Min(0) int x,
        @Min(0) int y,
        @Min(1) int w,
        @Min(1) int h,
        boolean enabled) {

    static WidgetLayoutDto from(DashboardLayoutEntry entry) {
        return new WidgetLayoutDto(
                entry.getWidgetKey(),
                entry.getX(),
                entry.getY(),
                entry.getW(),
                entry.getH(),
                entry.isEnabled());
    }
}
