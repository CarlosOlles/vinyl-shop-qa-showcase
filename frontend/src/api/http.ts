/**
 * Base of the API client. `src/api/` is the only frontend layer that talks to
 * the backend (plan, "Contract tests"): pages call functions from here and never
 * build URLs or call `fetch` themselves, so every request the frontend makes is
 * covered by a Pact consumer test (D6, D11).
 */

/** Same-origin prefix of the REST API; the dev server proxies it to port 8080. */
export const API_BASE = '/api';

/**
 * Builds the URL of an API endpoint from its path, e.g. `/records` → `/api/records`.
 *
 * The URL is relative on purpose: Spring Boot serves the pages and the API from
 * one origin (ADR 0003), so there is no host to configure per environment.
 */
export function apiUrl(path: string): string {
  if (!path.startsWith('/')) {
    throw new Error(`API path must start with "/": ${path}`);
  }
  return `${API_BASE}${path}`;
}
