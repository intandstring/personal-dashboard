// Mirrors backend com.dashboard.modules.fitness DTOs
export interface Workout {
  id: number;
  date: string; // ISO yyyy-MM-dd
  type: string;
  durationMinutes: number;
  notes: string | null;
  createdAt: string;
}

export interface WorkoutRequest {
  date: string;
  type: string;
  durationMinutes: number;
  notes?: string | null;
}

export const WORKOUT_TYPES = ["run", "lift", "bike", "swim", "yoga", "climb", "other"] as const;
