package com.dashboard.modules.journal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A single dated note. The body is Markdown as typed — it is stored verbatim
 * and rendered on the client, so nothing here interprets or sanitises it.
 */
@Entity
@Table(name = "journal_entry")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class JournalEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "text")
    private String body;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Null until the entry is edited, which is what lets the UI say "edited". */
    @Column(name = "updated_at")
    private Instant updatedAt;

    public JournalEntry(String body) {
        this.body = body;
        this.createdAt = Instant.now();
    }

    public void update(String body) {
        this.body = body;
        this.updatedAt = Instant.now();
    }
}
