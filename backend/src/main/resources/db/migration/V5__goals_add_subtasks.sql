-- Checklist steps under a goal. Deliberately lighter than a goal: a title and a
-- done flag, no target/unit/deadline of their own.
--
-- A goal with subtasks derives its current_value from them (see
-- GoalService.recalculateFromSubtasks), so progress can never be logged
-- directly against such a goal and disagree with the boxes ticked under it.
CREATE TABLE goal_subtask (
    id         BIGSERIAL PRIMARY KEY,
    goal_id    BIGINT       NOT NULL REFERENCES goal (id) ON DELETE CASCADE,
    title      VARCHAR(200) NOT NULL,
    done       BOOLEAN      NOT NULL DEFAULT false,
    sort_order INT          NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_goal_subtask_goal_id ON goal_subtask (goal_id);
