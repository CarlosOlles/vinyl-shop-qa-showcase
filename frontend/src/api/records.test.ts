/**
 * Unit tests for the catalogue functions of the API client.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: the catalogue asks for the wrong page or a malformed query
 *   string (docs/api-conventions.md, section 5: `page` is zero-based), a filter or the
 *   order is lost or badly encoded on its way to the API, or the detail page asks for the wrong
 *   record.
 * - Why this layer: building the request is pure logic; the response shape the
 *   real API returns is pinned by the Pact consumer tests (Task 28).
 * - Real / mocked: the client functions are real; `fetch` is a stub that
 *   records the URL and returns a canned body.
 */
import { describe, expect, it } from 'vitest';
import {
  getFacets,
  getRecord,
  listRecords,
  type Facets,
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

  it('sends every filter that is set, with the parameter names of the API', async () => {
    const seen: string[] = [];

    await listRecords(
      {
        page: 0,
        q: 'davis',
        yearFrom: 1950,
        yearTo: 1960,
        label: 'Columbia',
        style: 'Jazz',
        format: 'LP',
      },
      recordingFetch(seen),
    );

    expect(seen).toEqual([
      '/api/records?page=0&q=davis&yearFrom=1950&yearTo=1960&label=Columbia&style=Jazz&format=LP',
    ]);
  });

  it('sends the order next to the filters', async () => {
    const seen: string[] = [];

    await listRecords({ page: 1, style: 'Jazz', sort: 'PRICE_DESC' }, recordingFetch(seen));

    expect(seen).toEqual(['/api/records?page=1&style=Jazz&sort=PRICE_DESC']);
  });

  // Edge case: `&`, `%`, `+` and accents are ordinary characters in names; sent
  // raw, they would cut the value short or change it.
  it('encodes special characters in the search and the filters', async () => {
    const seen: string[] = [];

    await listRecords({ page: 0, q: '100% + Camarón', label: 'A&M' }, recordingFetch(seen));

    const sent = new URL(seen[0] ?? '', 'http://shop.test').searchParams;
    expect(sent.get('q')).toBe('100% + Camarón');
    expect(sent.get('label')).toBe('A&M');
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

describe('getFacets', () => {
  it('requests the filter values that exist in the catalogue and returns them', async () => {
    const seen: string[] = [];
    const facets: Facets = {
      labels: ['Blue Note', 'Columbia'],
      styles: ['Jazz'],
      formats: ['EP', 'LP'],
      minYear: 1954,
      maxYear: 2018,
    };

    const result = await getFacets(recordingFetch(seen, facets));

    expect(seen).toEqual(['/api/records/facets']);
    expect(result).toEqual(facets);
  });
});
