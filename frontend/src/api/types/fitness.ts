// Mirrors backend com.dashboard.modules.fitness DTOs
export interface Workout {
  id: number;
  date: string; // ISO yyyy-MM-dd
  type: string;
  durationMinutes: number;
  amount: number | null;
  notes: string | null;
  createdAt: string;
}

export interface WorkoutRequest {
  date: string;
  type: string;
  durationMinutes: number;
  amount?: number | null;
  notes?: string | null;
}

export const WORKOUT_TYPES = [
  "run",
  "walk",
  "lift",
  "bike",
  "swim",
  "yoga",
  "climb",
  "other",
] as const;

export type WorkoutType = (typeof WORKOUT_TYPES)[number];

/** Unit of the optional `amount` field, per type. Types without a unit log duration only. */
export const WORKOUT_AMOUNT_UNITS: Partial<Record<WorkoutType, string>> = {
  walk: "steps",
  run: "km",
  bike: "km",
  swim: "m",
};
