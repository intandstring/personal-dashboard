package com.dashboard.core.lookup;

import com.dashboard.core.error.BadRequestException;

/**
 * Only a status that names an end date may have one on the record it labels —
 * a game or watch item still in progress can never hold a stale finish date.
 * Games and watching enforce the identical rule over their own lookup table
 * ({@code game_status.end_date_label} / {@code watch_status.end_date_label}),
 * so it lives here once instead of twice.
 */
public final class EndDateRule {

    private EndDateRule() {
    }

    /**
     * @param hasEndDate the status's own {@code hasEndDate()}
     * @param statusLabel the status's display label, for the error message
     * @param subject     the sentence's subject, e.g. {@code "A game"} or
     *                    {@code "An item"} — callers supply their own article
     *                    and noun so the message reads naturally per module
     */
    public static void requireAllowed(boolean hasEndDate, String statusLabel, String subject) {
        if (!hasEndDate) {
            throw new BadRequestException(
                    "%s with status '%s' cannot have an end date".formatted(subject, statusLabel));
        }
    }
}
