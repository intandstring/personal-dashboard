/**
 * One page of upstream results, mirroring backend core.page.PageDto.
 *
 * Shared by both discovery widgets, which is why it sits here rather than in a
 * module's own types file.
 */
export interface PagedResult<T> {
  results: T[];
  page: number;
  totalPages: number;
}
