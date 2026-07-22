// Mirrors backend com.dashboard.modules.links DTOs
export interface Tag {
  id: number;
  name: string;
  /** Named palette slot; resolve with paletteColor(). */
  color: string;
}

export interface Link {
  id: number;
  name: string;
  url: string;
  description: string | null;
  createdAt: string;
  tags: Tag[];
}

export interface LinkRequest {
  name: string;
  url: string;
  description: string | null;
  /** Tag names as typed; the backend resolves or creates each. */
  tags: string[];
}
