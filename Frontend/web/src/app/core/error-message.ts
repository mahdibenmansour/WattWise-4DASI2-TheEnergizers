import { HttpErrorResponse } from '@angular/common/http';

/** Readable text for an error of our services (ProblemDetail format). */
export function errorMessage(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) return 'Unexpected error';
  if (error.status === 0 || error.status >= 500) return 'The service does not answer. Try again in a moment.';
  const fields = Object.entries((error.error?.errors ?? {}) as Record<string, string>);
  if (fields.length) return fields.map(([field, message]) => `${field}: ${message}`).join(' · ');
  return error.error?.detail ?? `Request refused (${error.status})`;
}
