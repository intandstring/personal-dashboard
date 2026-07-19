// Mirrors backend com.dashboard.modules.goals DTOs
export type GoalStatus = "ACTIVE" | "COMPLETED" | "ARCHIVED";

export interface Goal {
  id: number;
  title: string;
  description: string | null;
  targetValue: number;
  currentValue: number;
  unit: string | null;
  deadline: string | null;
  status: GoalStatus;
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

export const GOAL_STATUSES: GoalStatus[] = ["ACTIVE", "COMPLETED", "ARCHIVED"];
