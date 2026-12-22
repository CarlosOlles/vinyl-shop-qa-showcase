/**
 * Unit tests for the catalogue functions of the API client.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: the catalogue asks for the wrong page or a malformed query
 *   string (docs/api-conventions.md, section 5: `page` is zero-based), or the
 *   detail page asks for the wrong record.
 * - Why this layer: building the request is pure logic; the response shape the
 *   real API returns is pinned by the Pact consumer tests (Task 28).
 * - Real / mocked: `listRecords` and `getRecord` are real; `fetch` is a stub that
 *   records the URL and returns a canned body.
 */
import { describe, expect, it } from 'vitest';
import {
  getRecord,
  listRecords,
  type Page,
  type RecordDetail,
  type RecordSummary,
} from './records';

const emptyPage: Page<RecordSummary> = {
  content: [],
  page: 2,
  size: 20,
  totalElements: 0,
  totalPages: 0,
};

const kindOfBlue: RecordDetail = {
  id: 42,
  artist: 'Miles Davis',
  title: 'Kind of Blue',
  year: 1959,
  label: 'Columbia',
  style: 'Jazz',
  format: 'LP',
  price: '19.90',
  stock: 3,
};

function recordingFetch(seen: string[], body: unknown = emptyPage): typeof fetch {
  return (input) => {
    seen.push(input instanceof Request ? input.url : input.toString());
    return Promise.resolve(Response.json(body));
  };
}

describe('listRecords', () => {
  it('requests the given zero-based page of the catalogue and returns the envelope', async () => {
    const seen: string[] = [];

    const page = await listRecords({ page: 2 }, recordingFetch(seen));

    expect(seen).toEqual(['/api/records?page=2']);
    expect(page).toEqual(emptyPage);
  });

  it('sends the page size only when one is given', async () => {
    const seen: string[] = [];

    await listRecords({ page: 0, size: 5 }, recordingFetch(seen));

    expect(seen).toEqual(['/api/records?page=0&size=5']);
  });
});

describe('getRecord', () => {
  it('requests the record by its id and returns it', async () => {
    const seen: string[] = [];

    const record = await getRecord(42, recordingFetch(seen, kindOfBlue));

    expect(seen).toEqual(['/api/records/42']);
    expect(record).toEqual(kindOfBlue);
  });
});
