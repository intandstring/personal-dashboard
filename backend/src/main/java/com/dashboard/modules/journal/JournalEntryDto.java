package com.dashboard.modules.journal;

import java.time.Instant;

public record JournalEntryDto(
        Long id,
        String body,
        Instant createdAt,
        Instant updatedAt) {

    static JournalEntryDto from(JournalEntry entry) {
        return new JournalEntryDto(
                entry.getId(),
                entry.getBody(),
                entry.getCreatedAt(),
                entry.getUpdatedAt());
    }
}
