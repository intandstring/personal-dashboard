package com.dashboard.modules.goals;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Ticking a subtask has to feed the trend chart: {@code logProgress} refuses
 * manual entries on a goal that owns subtasks, so if the checklist logged
 * nothing a goal tracked that way could never build a history at all.
 */
class GoalSubtaskProgressTest {

    private final GoalRepository goalRepository = mock(GoalRepository.class);
    private final GoalProgressRepository progressRepository = mock(GoalProgressRepository.class);
    private final GoalStatusRepository statusRepository = mock(GoalStatusRepository.class);
    private final GoalSubtaskRepository subtaskRepository = mock(GoalSubtaskRepository.class);
    private final GoalService service = new GoalService(
            goalRepository, progressRepository, statusRepository, subtaskRepository);

    private static final long GOAL_ID = 6L;

    /** The id is generated on persist, so a detached test goal has to be given one. */
    private Goal goal(double current) {
        var goal = new Goal("Sell items", null, 100, current, null, null, "ACTIVE");
        ReflectionTestUtils.setField(goal, "id", GOAL_ID);
        return goal;
    }

    /** Stubs the checklist as {@code done} of {@code total} ticked off. */
    private void checklist(long total, long done) {
        when(subtaskRepository.countByGoalId(any())).thenReturn(total);
        when(subtaskRepository.countByGoalIdAndDoneTrue(any())).thenReturn(done);
    }

    private GoalSubtask subtaskOf(Goal goal) {
        var subtask = new GoalSubtask(goal, "List the camera", false, 0);
        when(subtaskRepository.findById(any())).thenReturn(Optional.of(subtask));
        return subtask;
    }

    private GoalProgress captureLoggedPoint() {
        var captor = ArgumentCaptor.forClass(GoalProgress.class);
        verify(progressRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void tickingASubtaskLogsAProgressPoint() {
        var g = goal(0);
        subtaskOf(g);
        checklist(5, 1);

        service.updateSubtask(GOAL_ID, 1L, new GoalSubtaskRequest("List the camera", true));

        var logged = captureLoggedPoint();
        assertThat(logged.getValue()).isEqualTo(20.0);
        assertThat(logged.getNote()).isEqualTo("1 of 5 subtasks done");
        assertThat(g.getCurrentValue()).isEqualTo(20.0);
    }

    /** Un-ticking walks the goal backwards, and the chart says so. */
    @Test
    void untickingLogsTheStepDown() {
        var g = goal(40);
        subtaskOf(g);
        checklist(5, 1);

        service.updateSubtask(GOAL_ID, 1L, new GoalSubtaskRequest("List the camera", false));

        assertThat(captureLoggedPoint().getValue()).isEqualTo(20.0);
    }

    /** Renaming moves nothing, so it must not litter the history with a flat point. */
    @Test
    void anEditThatMovesNothingLogsNothing() {
        var g = goal(20);
        subtaskOf(g);
        checklist(5, 1);

        service.updateSubtask(GOAL_ID, 1L, new GoalSubtaskRequest("List the A7V", false));

        verify(progressRepository, never()).save(any());
        assertThat(g.getCurrentValue()).isEqualTo(20.0);
    }

    /** A sixth subtask rescales 1/5 to 1/6 — a real move, so it is recorded. */
    @Test
    void addingASubtaskRescalesAndLogs() {
        var g = goal(20);
        when(goalRepository.findById(any())).thenReturn(Optional.of(g));
        when(subtaskRepository.maxSortOrder(any())).thenReturn(4);
        when(subtaskRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        checklist(6, 1);

        service.addSubtask(GOAL_ID, new GoalSubtaskRequest("Ship the lens", false));

        var logged = captureLoggedPoint();
        assertThat(logged.getValue()).isEqualTo(16.67);
        assertThat(logged.getNote()).isEqualTo("1 of 6 subtasks done");
    }

    /** Deleting the last one returns the goal to manual tracking, unmoved and unlogged. */
    @Test
    void deletingTheLastSubtaskLogsNothing() {
        var g = goal(20);
        subtaskOf(g);
        checklist(0, 0);

        service.deleteSubtask(GOAL_ID, 1L);

        verify(progressRepository, never()).save(any());
        assertThat(g.getCurrentValue()).isEqualTo(20.0);
    }
}
