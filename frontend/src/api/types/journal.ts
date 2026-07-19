// Mirrors backend com.dashboard.modules.journal DTOs
export interface JournalEntry {
  id: number;
  /** Markdown source as typed. */
  body: string;
  createdAt: string;
  /** Null until the entry has been edited. */
  updatedAt: string | null;
}

export interface JournalEntryRequest {
  body: string;
}
