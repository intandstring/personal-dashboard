// Mirrors backend com.dashboard.modules.goals DTOs.
// Status codes live in the goal_status table; fetch them with useGoalStatuses().
export type GoalStatus = string;

export interface Goal {
  id: number;
  title: string;
  description: string | null;
  targetValue: number;
  currentValue: number;
  unit: string | null;
  deadline: string | null;
  status: GoalStatus;
  /** Checklist summary; when subtaskCount > 0 the goal's progress is derived. */
  subtaskCount: number;
  subtasksDone: number;
}

export interface GoalRequest {
  title: string;
  description?: string | null;
  targetValue: number;
  currentValue: number;
  unit?: string | null;
  deadline?: string | null;
  status: GoalStatus;
}

export interface GoalProgress {
  id: number;
  goalId: number;
  value: number;
  loggedAt: string;
  note: string | null;
}

export interface GoalProgressRequest {
  value: number;
  note?: string | null;
}

export interface GoalSubtask {
  id: number;
  goalId: number;
  title: string;
  done: boolean;
  sortOrder: number;
}

export interface GoalSubtaskRequest {
  title: string;
  done: boolean;
}

/** Goals in this status are what the Goals widget lists by default. */
export const STATUS_ACTIVE = "ACTIVE";
