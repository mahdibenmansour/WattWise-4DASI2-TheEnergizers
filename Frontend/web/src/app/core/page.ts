/** Page format shared by all WattWise services. */
export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
}
