package com.dashboard.modules.watching;

import java.time.LocalDate;
import java.util.Map;

public record WatchItemDto(
        Long id,
        String title,
        String mediaType,
        String status,
        Integer tmdbId,
        String posterPath,
        Integer releaseYear,
        String overview,
        Integer rating,
        Double tmdbRating,
        Integer season,
        Integer episode,
        Integer totalSeasons,
        Map<Integer, Integer> seasonEpisodeCounts,
        Boolean seriesEnded,
        LocalDate startedAt,
        LocalDate endedAt,
        String notes) {

    static WatchItemDto from(WatchItem item) {
        return new WatchItemDto(
                item.getId(),
                item.getTitle(),
                item.getMediaType(),
                item.getStatus(),
                item.getTmdbId(),
                item.getPosterPath(),
                item.getReleaseYear(),
                item.getOverview(),
                item.getRating(),
                item.getTmdbRating(),
                item.getSeason(),
                item.getEpisode(),
                item.getTotalSeasons(),
                item.getSeasonEpisodeCounts(),
                item.getSeriesEnded(),
                item.getStartedAt(),
                item.getEndedAt(),
                item.getNotes());
    }
}
