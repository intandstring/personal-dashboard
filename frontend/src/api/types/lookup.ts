// Mirrors backend com.dashboard.core.lookup.LookupDto
export interface LookupValue {
  code: string;
  label: string;
  /** Name of a lucide icon; resolved by widgets/lookupIcons.ts. Absent = text only. */
  icon?: string;
  /** Pre-selected in forms; independent of display order. */
  isDefault: boolean;
}

/** The row flagged as default, falling back to the first. */
export function defaultCode(values: LookupValue[] | undefined): string {
  const list = values ?? [];
  return (list.find((v) => v.isDefault) ?? list[0])?.code ?? "";
}

/** The label for `code`, or the raw code itself when `values` hasn't loaded it. */
export function lookupLabel(values: LookupValue[] | undefined, code: string): string {
  return (values ?? []).find((v) => v.code === code)?.label ?? code;
}

/** Mirrors com.dashboard.modules.fitness.WorkoutTypeDto */
export interface WorkoutTypeValue extends LookupValue {
  /** Unit for a workout's optional amount; absent means duration only. */
  amountUnit?: string;
}
