/**
 * Unit tests for the catalogue page's logic: the page number in the address
 * bar and what the page shows for each API answer.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: an off-by-one between the one-based page people see
 *   (`/?page=2`) and the API's zero-based `page` (docs/api-conventions.md,
 *   section 5); a hand-edited query string breaking the page; wrong pagination
 *   links at the first and last page, or links that drop the active filters or
 *   the order;
 *   empty and error states that say nothing useful or render an API message as
 *   HTML.
 * - Why this layer: all of it is pure logic over the query string and the API's
 *   page envelope, so it is tested here without a browser. The DOM wiring
 *   (`catalogue.ts`) is tested in catalogue.dom.test.ts and by Playwright.
 * - Real / mocked: everything is real; the API answers are hand-written page
 *   envelopes and `ApiError`s, nothing is mocked.
 */
import { describe, expect, it } from 'vitest';
import { ApiError } from '../api/client';
import type { Page, RecordSummary } from '../api/records';
import { catalogueView, errorView, pageFromSearch, toApiPage } from './catalogue-view';

function record(overrides: Partial<RecordSummary> = {}): RecordSummary {
  return {
    id: 42,
    artist: 'Miles Davis',
    title: 'Kind of Blue',
    year: 1959,
    label: 'Columbia',
    style: 'Jazz',
    format: 'LP',
    price: '19.90',
    stock: 3,
    ...overrides,
  };
}

function page(overrides: Partial<Page<RecordSummary>> = {}): Page<RecordSummary> {
  return { content: [record()], page: 0, size: 20, totalElements: 57, totalPages: 3, ...overrides };
}

describe('pageFromSearch', () => {
  it('reads the one-based page from the query string', () => {
    expect(pageFromSearch('?page=2')).toBe(2);
  });

  it('defaults to the first page when there is no page parameter', () => {
    expect(pageFromSearch('')).toBe(1);
  });

  // Edge case: people edit the address bar; anything that is not a whole number
  // of at least 1 falls back to page 1 instead of sending the API a 400.
  it.each(['?page=0', '?page=-1', '?page=abc', '?page=1.5', '?page=', '?page=2e1', '?page=%202'])(
    'falls back to the first page for %s',
    (search) => {
      expect(pageFromSearch(search)).toBe(1);
    },
  );

  // Edge case: the API's `page` is a 32-bit int; one more would be a 400, and
  // a number beyond 2^53 would lose precision in JavaScript.
  it('accepts the largest page the API can take and rejects the next one', () => {
    expect(pageFromSearch('?page=2147483648')).toBe(2147483648);
    expect(pageFromSearch('?page=2147483649')).toBe(1);
    expect(pageFromSearch('?page=99999999999999999999')).toBe(1);
  });
});

describe('toApiPage', () => {
  it('maps the one-based page people see to the zero-based API page', () => {
    expect(toApiPage(1)).toBe(0);
    expect(toApiPage(3)).toBe(2);
  });
});

describe('catalogueView', () => {
  it('lists each record with a link to its detail page, its details and its price', () => {
    const view = catalogueView(page(), 1, {});

    expect(view.kind).toBe('list');
    expect(view.kind === 'list' && view.records).toEqual([
      {
        id: 42,
        href: '/record.html?id=42',
        title: 'Kind of Blue',
        artist: 'Miles Davis',
        details: '1959 · Columbia · Jazz · LP',
        price: '€19.90',
        availability: 'In stock',
      },
    ]);
  });

  it('marks a record with no stock as sold out', () => {
    const view = catalogueView(page({ content: [record({ stock: 0 })] }), 1, {});

    expect(view.kind === 'list' && view.records[0]?.availability).toBe('Sold out');
  });

  it('shows the price string as the API sent it, without float rounding', () => {
    const view = catalogueView(page({ content: [record({ price: '0.10' })] }), 1, {});

    expect(view.kind === 'list' && view.records[0]?.price).toBe('€0.10');
  });

  it('links to the previous and next page from a middle page', () => {
    const view = catalogueView(page({ page: 1 }), 2, {});

    expect(view.kind === 'list' && view.pagination).toEqual({
      label: 'Page 2 of 3',
      previousHref: '/?page=1',
      nextHref: '/?page=3',
    });
  });

  it('has no previous link on the first page', () => {
    const view = catalogueView(page(), 1, {});

    expect(view.kind === 'list' && view.pagination.previousHref).toBeNull();
  });

  it('has no next link on the last page', () => {
    const view = catalogueView(page({ page: 2 }), 3, {});

    expect(view.kind === 'list' && view.pagination.nextHref).toBeNull();
  });

  it('summarises how many records the catalogue has', () => {
    expect(catalogueView(page(), 1, {})).toMatchObject({ summary: '57 records' });
    expect(catalogueView(page({ totalElements: 1, totalPages: 1 }), 1, {})).toMatchObject({
      summary: '1 record',
    });
  });

  it('shows the empty state when the catalogue has no records', () => {
    const view = catalogueView(page({ content: [], totalElements: 0, totalPages: 0 }), 1, {});

    expect(view).toEqual({ kind: 'empty', message: 'There are no records in the catalogue yet.' });
  });

  // Edge case: the API answers a page past the last one with 200 and an empty
  // `content` (section 5); a bookmark like /?page=9 must lead back, not look
  // like an empty shop.
  it('offers the last page when the requested page is past the end', () => {
    const view = catalogueView(page({ content: [], page: 8 }), 9, {});

    expect(view).toEqual({
      kind: 'out-of-range',
      message: 'Page 9 does not exist. The catalogue has 3 pages.',
      lastPageHref: '/?page=3',
    });
  });
});

describe('catalogueView with a search or filters', () => {
  it('keeps the filters in the pagination links', () => {
    const view = catalogueView(page({ page: 1 }), 2, { q: 'miles davis', style: 'Jazz' });

    expect(view.kind === 'list' && view.pagination).toMatchObject({
      previousHref: '/?q=miles+davis&style=Jazz&page=1',
      nextHref: '/?q=miles+davis&style=Jazz&page=3',
    });
  });

  // An empty result must not read like an empty shop.
  it('says that nothing matches instead of that the catalogue is empty', () => {
    const noMatch = page({ content: [], totalElements: 0, totalPages: 0 });

    expect(catalogueView(noMatch, 1, { q: 'zzz' })).toEqual({
      kind: 'empty',
      message: 'No records match your search and filters.',
    });
  });

  it('keeps the filters in the link to the last page', () => {
    const view = catalogueView(page({ content: [], page: 8 }), 9, { style: 'Jazz' });

    expect(view).toEqual({
      kind: 'out-of-range',
      message: 'Page 9 does not exist. The results have 3 pages.',
      lastPageHref: '/?style=Jazz&page=3',
    });
  });
});

describe('catalogueView with an order', () => {
  it('keeps the order in the links to the previous, the next and the last page', () => {
    const query = { style: 'Jazz', sort: 'PRICE_DESC' } as const;

    const middle = catalogueView(page({ page: 1 }), 2, query);
    const pastTheEnd = catalogueView(page({ content: [], page: 8 }), 9, query);

    expect(middle.kind === 'list' && middle.pagination).toMatchObject({
      previousHref: '/?style=Jazz&sort=PRICE_DESC&page=1',
      nextHref: '/?style=Jazz&sort=PRICE_DESC&page=3',
    });
    expect(pastTheEnd).toMatchObject({ lastPageHref: '/?style=Jazz&sort=PRICE_DESC&page=3' });
  });

  // Edge case: the order is in the address like a filter, but these are not "results".
  it('talks about the whole catalogue when there is an order and no filter', () => {
    expect(catalogueView(page({ content: [], page: 8 }), 9, { sort: 'PRICE_ASC' })).toMatchObject({
      message: 'Page 9 does not exist. The catalogue has 3 pages.',
    });
  });
});

describe('errorView', () => {
  it("shows the API's detail for a Problem Details error", () => {
    const error = new ApiError(
      400,
      'Bad Request',
      "Failed to convert 'page' with value: '<b>x</b>'",
    );

    expect(errorView(error)).toEqual({
      kind: 'error',
      message: "Failed to convert 'page' with value: '<b>x</b>'",
    });
  });

  it('shows a generic message when the request did not reach the API', () => {
    expect(errorView(new TypeError('Failed to fetch'))).toEqual({
      kind: 'error',
      message: 'The catalogue could not be loaded. Check your connection and try again.',
    });
  });
});
