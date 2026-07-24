package com.dashboard.modules.games;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Game statuses carry more than the shared lookup shape: {@code endDateLabel}
 * tells the UI whether to offer an end date and what to call it.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GameStatusDto(
        String code, String label, String endDateLabel, boolean isDefault, boolean tracksStarted) {

    static GameStatusDto from(GameStatus status) {
        return new GameStatusDto(
                status.getCode(), status.getLabel(), status.getEndDateLabel(),
                status.isDefault(), status.tracksStarted());
    }
}
