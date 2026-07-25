package com.dashboard.core.layout;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** The pane ids in their new left-to-right order; must be every pane, exactly once. */
public record PaneReorderRequest(@NotEmpty List<Long> orderedIds) {
}
