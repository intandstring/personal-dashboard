package com.dashboard.modules.watching;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "watch_item")
public class WatchItem {

    /**
     * The two media types, matching the {@code media_type} check constraint and
     * TMDB's own vocabulary. These are branched on in code (only a series has
     * episode progress), so unlike the statuses they are constants, not a
     * lookup table.
     */
    public static final String MOVIE = "MOVIE";
    public static final String TV = "TV";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(name = "media_type", nullable = false, length = 8)
    private String mediaType;

    // Code validated against the watch_status lookup table.
    @Column(nullable = false, length = 16)
    private String status;

    /** TMDB identity, or null for an entry typed in by hand. */
    @Column(name = "tmdb_id")
    private Integer tmdbId;

    /** TMDB's relative image path; the frontend builds the CDN URL. */
    @Column(name = "poster_path", length = 200)
    private String posterPath;

    @Column(name = "release_year")
    private Integer releaseYear;

    @Column(columnDefinition = "text")
    private String overview;

    private Integer rating;

    /** Series progress; always null on a film (DB check constraint). */
    private Integer season;

    private Integer episode;

    /** From TMDB, for context next to the current season. */
    @Column(name = "total_seasons")
    private Integer totalSeasons;

    @Column(name = "started_at")
    private LocalDate startedAt;

    // Finish date or drop date depending on status; see watch_status.end_date_label.
    @Column(name = "ended_at")
    private LocalDate endedAt;

    @Column(columnDefinition = "text")
    private String notes;

    protected WatchItem() {
    }

    public WatchItem(String title, String mediaType, String status, Integer tmdbId,
                     String posterPath, Integer releaseYear, String overview, Integer rating,
                     Integer season, Integer episode, Integer totalSeasons,
                     LocalDate startedAt, LocalDate endedAt, String notes) {
        this.title = title;
        this.mediaType = mediaType;
        this.tmdbId = tmdbId;
        apply(status, posterPath, releaseYear, overview, rating,
                season, episode, totalSeasons, startedAt, endedAt, notes);
    }

    /**
     * Title and media type are updatable, but TMDB identity is not: it is what
     * the uniqueness rule is built on, and re-pointing an existing row at a
     * different title is an add-and-delete, not an edit.
     */
    public void update(String title, String status, String posterPath, Integer releaseYear,
                       String overview, Integer rating, Integer season, Integer episode,
                       Integer totalSeasons, LocalDate startedAt, LocalDate endedAt, String notes) {
        this.title = title;
        apply(status, posterPath, releaseYear, overview, rating,
                season, episode, totalSeasons, startedAt, endedAt, notes);
    }

    private void apply(String status, String posterPath, Integer releaseYear, String overview,
                       Integer rating, Integer season, Integer episode, Integer totalSeasons,
                       LocalDate startedAt, LocalDate endedAt, String notes) {
        this.status = status;
        this.posterPath = posterPath;
        this.releaseYear = releaseYear;
        this.overview = overview;
        this.rating = rating;
        this.season = season;
        this.episode = episode;
        this.totalSeasons = totalSeasons;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.notes = notes;
    }

    public boolean isSeries() {
        return TV.equals(mediaType);
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getMediaType() {
        return mediaType;
    }

    public String getStatus() {
        return status;
    }

    public Integer getTmdbId() {
        return tmdbId;
    }

    public String getPosterPath() {
        return posterPath;
    }

    public Integer getReleaseYear() {
        return releaseYear;
    }

    public String getOverview() {
        return overview;
    }

    public Integer getRating() {
        return rating;
    }

    public Integer getSeason() {
        return season;
    }

    public Integer getEpisode() {
        return episode;
    }

    public Integer getTotalSeasons() {
        return totalSeasons;
    }

    public LocalDate getStartedAt() {
        return startedAt;
    }

    public LocalDate getEndedAt() {
        return endedAt;
    }

    public String getNotes() {
        return notes;
    }
}
