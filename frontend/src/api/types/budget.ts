// Mirrors backend com.dashboard.modules.budget DTOs
export interface BudgetCategoryValue {
  code: string;
  label: string;
  icon: string;
  /** Income adds to the balance; everything else spends it. */
  isIncome: boolean;
  /** Named palette slot for the expense pie; absent renders neutral gray. */
  color?: string;
  isDefault: boolean;
}

export interface BudgetEntry {
  id: number;
  /** Code from the budget_category lookup table; see useBudgetCategories(). */
  category: string;
  amount: number;
  date: string; // ISO yyyy-MM-dd
  note: string | null;
}

export interface BudgetEntryRequest {
  category: string;
  amount: number;
  date: string;
  note?: string | null;
}
