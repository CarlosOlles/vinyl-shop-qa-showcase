/**
 * The one place that calls `fetch`. Every API function goes through `getJson` or
 * `sendJson`, so the request URL, the response parsing and the error mapping are
 * the same for every endpoint, and the Pact consumer tests (Task 28) exercise exactly the
 * code the pages run.
 */
import { apiUrl } from './http';

/**
 * A failed API call. Built from the RFC 9457 Problem Details body the API sends
 * for every error (docs/api-conventions.md, section 7), or from the status
 * alone when the body is something else (an HTML error page from a proxy).
 *
 * `detail` is safe to show to a person, but it may echo user input: render it
 * with `textContent`, never `innerHTML`.
 */
export class ApiError extends Error {
  readonly status: number;
  readonly title: string;
  readonly detail: string;

  constructor(status: number, title: string, detail: string) {
    super(`${String(status)} ${title}: ${detail}`);
    this.name = 'ApiError';
    this.status = status;
    this.title = title;
    this.detail = detail;
  }
}

/**
 * What to tell the shopper about a failure: the API's explanation, or `fallback`
 * for any other error.
 */
export function errorMessage(error: unknown, fallback: string): string {
  return error instanceof ApiError ? error.detail : fallback;
}

/**
 * Sends `GET /api<path>` and returns the parsed JSON body.
 *
 * @param path the endpoint path with its query string, starting with `/`
 * @param fetchFn the Fetch implementation; tests pass a stub
 * @throws ApiError when the API answers with a status outside 2xx
 */
export function getJson<T>(path: string, fetchFn: typeof fetch = fetch): Promise<T> {
  return requestJson<T>(path, { headers: { Accept: 'application/json' } }, fetchFn);
}

/**
 * Sends a change to `/api<path>` and returns the parsed JSON body. The browser goes on
 * sending it when the page closes: `keepalive`, for bodies up to 64 KiB
 * (https://developer.mozilla.org/en-US/docs/Web/API/RequestInit#keepalive).
 *
 * @param method the HTTP method
 * @param path the endpoint path, starting with `/`
 * @param body sent as JSON; `undefined` sends no body
 * @param fetchFn the Fetch implementation; tests pass a stub
 * @throws ApiError when the API answers with a status outside 2xx
 */
export function sendJson<T>(
  method: 'POST' | 'PUT' | 'DELETE',
  path: string,
  body: object | undefined,
  fetchFn: typeof fetch = fetch,
): Promise<T> {
  const init: RequestInit =
    body === undefined
      ? { method, keepalive: true, headers: { Accept: 'application/json' } }
      : {
          method,
          keepalive: true,
          headers: { Accept: 'application/json', 'Content-Type': 'application/json' },
          body: JSON.stringify(body),
        };
  return requestJson<T>(path, init, fetchFn);
}

async function requestJson<T>(path: string, init: RequestInit, fetchFn: typeof fetch): Promise<T> {
  const response = await fetchFn(apiUrl(path), init);
  if (!response.ok) {
    throw await toApiError(response);
  }
  // The API is the shop's own backend on the same origin (ADR 0003); its shape
  // is pinned by Pact and openapi-diff, so the body is not re-validated here.
  return (await response.json()) as T;
}

async function toApiError(response: Response): Promise<ApiError> {
  const fallbackTitle = response.statusText || 'Error';
  const fallbackDetail = `The shop could not answer (HTTP ${String(response.status)}). Please try again.`;
  const contentType = response.headers.get('Content-Type') ?? '';
  if (!contentType.includes('application/problem+json')) {
    return new ApiError(response.status, fallbackTitle, fallbackDetail);
  }
  const body: unknown = await response.json().catch(() => null);
  const problem =
    typeof body === 'object' && body !== null ? (body as Record<string, unknown>) : {};
  return new ApiError(
    response.status,
    nonEmptyString(problem['title']) ?? fallbackTitle,
    nonEmptyString(problem['detail']) ?? fallbackDetail,
  );
}

function nonEmptyString(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim() !== '' ? value : undefined;
}
