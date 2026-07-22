package com.dashboard.modules.watching;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Watch statuses carry more than the shared lookup shape: {@code endDateLabel}
 * tells the UI whether to offer an end date and what to call it.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WatchStatusDto(String code, String label, String endDateLabel, boolean isDefault) {

    static WatchStatusDto from(WatchStatus status) {
        return new WatchStatusDto(
                status.getCode(), status.getLabel(), status.getEndDateLabel(), status.isDefault());
    }
}
