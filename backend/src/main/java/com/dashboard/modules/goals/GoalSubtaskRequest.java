package com.dashboard.modules.goals;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GoalSubtaskRequest(@NotBlank @Size(max = 200) String title, boolean done) {
}
