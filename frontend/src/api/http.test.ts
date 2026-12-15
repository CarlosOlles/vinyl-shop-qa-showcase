/**
 * Unit tests for the API URL builder.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: a page requests a wrong URL (missing `/api` prefix or a
 *   malformed path) and gets the HTML of a static page instead of JSON.
 * - Why this layer: pure string logic, no network or DOM involved.
 * - Real / mocked: everything is real; nothing is mocked.
 */
import { describe, expect, it } from 'vitest';
import { apiUrl } from './http';

describe('apiUrl', () => {
  it('prefixes the path with the same-origin API base', () => {
    expect(apiUrl('/records')).toBe('/api/records');
  });

  it('keeps the query string untouched', () => {
    expect(apiUrl('/records?style=flamenco&page=2')).toBe('/api/records?style=flamenco&page=2');
  });

  // Edge case: "records" without a slash would silently become "/apirecords".
  it('rejects a path without a leading slash', () => {
    expect(() => apiUrl('records')).toThrow('API path must start with "/"');
  });
});
