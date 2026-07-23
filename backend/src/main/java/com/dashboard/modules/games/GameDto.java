package com.dashboard.modules.games;

import java.time.LocalDate;

public record GameDto(
        Long id,
        String title,
        String platform,
        String status,
        Integer rating,
        double hoursPlayed,
        LocalDate startedAt,
        LocalDate endedAt,
        String notes,
        Integer igdbId,
        String igdbCoverId,
        LocalDate releasedAt,
        Double igdbRating,
        String developer,
        Integer hoursToBeat) {

    static GameDto from(Game game) {
        return new GameDto(
                game.getId(),
                game.getTitle(),
                game.getPlatform(),
                game.getStatus(),
                game.getRating(),
                game.getHoursPlayed(),
                game.getStartedAt(),
                game.getEndedAt(),
                game.getNotes(),
                game.getIgdbId(),
                game.getIgdbCoverId(),
                game.getReleasedAt(),
                game.getIgdbRating(),
                game.getDeveloper(),
                game.getHoursToBeat());
    }
}
