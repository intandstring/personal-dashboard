package com.dashboard.modules.games;

import java.time.LocalDate;

public record GameDto(
        Long id,
        String title,
        GamePlatform platform,
        GameStatus status,
        Integer rating,
        double hoursPlayed,
        LocalDate startedAt,
        LocalDate finishedAt,
        String notes) {

    static GameDto from(Game game) {
        return new GameDto(
                game.getId(),
                game.getTitle(),
                game.getPlatform(),
                game.getStatus(),
                game.getRating(),
                game.getHoursPlayed(),
                game.getStartedAt(),
                game.getFinishedAt(),
                game.getNotes());
    }
}
