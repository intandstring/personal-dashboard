// Mirrors backend com.dashboard.modules.planner DTOs

export interface PlannerCategoryValue {
  code: string;
  label: string;
  /** Named palette slot; resolve with paletteColor() from lib/palette. */
  color: string;
  isDefault: boolean;
}

export interface PlannerEvent {
  id: number;
  title: string;
  /** Code from the planner_category lookup table. */
  category: string;
  date: string; // ISO yyyy-MM-dd
  /** Last day covered (inclusive); absent for a single-day event. All-day only. */
  endDate?: string;
  /** "HH:mm:ss"; absent means an all-day event. */
  startTime?: string;
  /** "HH:mm:ss"; requires startTime and must be after it. */
  endTime?: string;
  notes?: string;
}

export interface PlannerEventRequest {
  title: string;
  category: string;
  date: string;
  endDate?: string | null;
  startTime?: string | null;
  endTime?: string | null;
  notes?: string | null;
}
