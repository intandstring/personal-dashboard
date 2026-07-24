// Mirrors backend com.dashboard.modules.fitness DTOs
export interface Workout {
  id: number;
  date: string; // ISO yyyy-MM-dd
  /** Code from the workout_type lookup table; see useWorkoutTypes(). */
  type: string;
  durationMinutes: number;
  /** "HH:mm:ss" time of day it was done; absent when not recorded. */
  startTime?: string;
  amount: number | null;
  notes: string | null;
  createdAt: string;
}

export interface WorkoutRequest {
  date: string;
  type: string;
  durationMinutes: number;
  startTime?: string | null;
  amount?: number | null;
  notes?: string | null;
}
