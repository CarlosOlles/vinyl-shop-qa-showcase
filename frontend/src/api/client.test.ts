/**
 * Unit tests for the API client's request and error handling.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: a failed request is shown as a crash or as a misleading
 *   message, because an RFC 9457 Problem Details body (docs/api-conventions.md,
 *   section 7) or a non-JSON error page is not turned into one typed error.
 * - Why this layer: the mapping is pure logic around `fetch`; no server or DOM
 *   is needed. What the real API answers is pinned by the Pact tests (Task 28).
 * - Real / mocked: `getJson` and `ApiError` are real; `fetch` is replaced by a
 *   stub returning real `Response` objects (Node's built-in Fetch API).
 */
import { describe, expect, it } from 'vitest';
import { ApiError, errorMessage, getJson } from './client';

function stubFetch(response: Response, seen: string[] = []): typeof fetch {
  return (input) => {
    seen.push(input instanceof Request ? input.url : input.toString());
    return Promise.resolve(response);
  };
}

function problem(body: unknown, status: number): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/problem+json' },
  });
}

describe('getJson', () => {
  it('requests the endpoint under the API base and returns the parsed body', async () => {
    const seen: string[] = [];
    const fetchFn = stubFetch(Response.json({ answer: 42 }), seen);

    const body = await getJson<{ answer: number }>('/records?page=0', fetchFn);

    expect(body).toEqual({ answer: 42 });
    expect(seen).toEqual(['/api/records?page=0']);
  });

  it('turns a Problem Details answer into an ApiError carrying status and detail', async () => {
    const fetchFn = stubFetch(
      problem(
        {
          title: 'Bad Request',
          status: 400,
          detail: 'page must be greater than or equal to 0.',
          instance: '/api/records',
        },
        400,
      ),
    );

    const error = await getJson('/records?page=-1', fetchFn).catch((e: unknown) => e);

    expect(error).toBeInstanceOf(ApiError);
    expect(error).toMatchObject({
      status: 400,
      title: 'Bad Request',
      detail: 'page must be greater than or equal to 0.',
    });
  });

  // Edge case: a proxy or the servlet container can answer with an HTML page
  // (docs/api-conventions.md, section 7, "Limit"); the error must still be typed.
  it('builds an ApiError from the status when the error body is not Problem Details', async () => {
    const fetchFn = stubFetch(
      new Response('<html>Bad Gateway</html>', {
        status: 502,
        statusText: 'Bad Gateway',
        headers: { 'Content-Type': 'text/html' },
      }),
    );

    const error = await getJson('/records', fetchFn).catch((e: unknown) => e);

    expect(error).toBeInstanceOf(ApiError);
    expect(error).toMatchObject({
      status: 502,
      title: 'Bad Gateway',
      detail: 'The shop could not answer (HTTP 502). Please try again.',
    });
  });

  // Edge case: a Problem Details body missing `detail` must not show "undefined".
  it('falls back to the generic sentence when the Problem Details has no detail', async () => {
    const fetchFn = stubFetch(problem({ title: 'Not Found', status: 404 }, 404));

    const error = await getJson('/records/1', fetchFn).catch((e: unknown) => e);

    expect(error).toMatchObject({
      status: 404,
      title: 'Not Found',
      detail: 'The shop could not answer (HTTP 404). Please try again.',
    });
  });
});

describe('errorMessage', () => {
  it("shows the API's own explanation", () => {
    const error = new ApiError(404, 'Not Found', 'Record 42 was not found.');

    expect(errorMessage(error, 'Try again.')).toBe('Record 42 was not found.');
  });

  // Edge case: "Failed to fetch" and other browser errors are not for shoppers.
  it('shows the fallback for any other failure', () => {
    expect(errorMessage(new TypeError('Failed to fetch'), 'Try again.')).toBe('Try again.');
  });
});
