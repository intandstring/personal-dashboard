package com.dashboard.modules.goals;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * A goal with subtasks reports the share of them ticked off, expressed in its
 * own target/unit so the progress bar and the chart stay comparable.
 */
class GoalRollupTest {

    private Goal goal(double target, double current) {
        return new Goal("Read 24 books", null, target, current, "books", null, "ACTIVE");
    }

    @Test
    void progressIsTheShareOfSubtasksDoneScaledToTarget() {
        Goal g = goal(24, 0);

        g.recalculateFrom(4, 3);

        assertThat(g.getCurrentValue()).isEqualTo(18.0);
    }

    @Test
    void allSubtasksDoneReachesTheTarget() {
        Goal g = goal(24, 0);

        g.recalculateFrom(5, 5);

        assertThat(g.getCurrentValue()).isEqualTo(24.0);
    }

    @Test
    void unevenSplitsRoundToTwoDecimals() {
        Goal g = goal(10, 0);

        g.recalculateFrom(3, 1);

        assertThat(g.getCurrentValue()).isEqualTo(3.33);
    }

    /** Deleting the last subtask returns the goal to manual tracking untouched. */
    @Test
    void noSubtasksLeavesTheValueAlone() {
        Goal g = goal(24, 7);

        g.recalculateFrom(0, 0);

        assertThat(g.getCurrentValue()).isEqualTo(7.0);
    }
}
