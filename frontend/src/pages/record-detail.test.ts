/**
 * Unit tests for the record detail page's logic: the record id in the address
 * bar and what the page shows for each API answer.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: a field missing from the page or a price changed by float
 *   rounding; a missing, malformed or unknown id showing a technical error (or
 *   sending the API a pointless request) instead of the not-found message; a
 *   server failure being mistaken for a record that does not exist.
 * - Why this layer: all of it is logic over the query string and the API's
 *   answer, so it needs no browser. The DOM wiring (`record-detail.ts`) is
 *   tested in record-detail.dom.test.ts and by Playwright.
 * - Real / mocked: the page logic is real; the API function is a stub that
 *   returns a hand-written record or rejects with an `ApiError`.
 */
import { describe, expect, it, vi } from 'vitest';
import { ApiError } from '../api/client';
import type { RecordDetail } from '../api/records';
import { loadRecordView, recordIdFromSearch } from './record-detail-view';

function record(overrides: Partial<RecordDetail> = {}): RecordDetail {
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

const notFound = {
  kind: 'not-found',
  documentTitle: 'Record not found | Vinyl Shop',
  message: 'We could not find this record. It may have been removed, or the link may be wrong.',
};

describe('recordIdFromSearch', () => {
  it('reads the record id from the query string', () => {
    expect(recordIdFromSearch('?id=42')).toBe(42);
  });

  // Edge case: beyond 2^53 - 1 JavaScript rounds the number, so the page would
  // silently ask for a different record than the one in the address.
  it('accepts the largest exact integer and rejects the next one', () => {
    expect(recordIdFromSearch('?id=9007199254740991')).toBe(9007199254740991);
    expect(recordIdFromSearch('?id=9007199254740992')).toBeNull();
  });
});

describe('loadRecordView', () => {
  it('shows every field of the record named in the query string', async () => {
    const fetchRecord = vi.fn(() => Promise.resolve(record()));

    const view = await loadRecordView('?id=42', fetchRecord);

    expect(fetchRecord).toHaveBeenCalledExactlyOnceWith(42);
    expect(view).toEqual({
      kind: 'record',
      id: 42,
      documentTitle: 'Kind of Blue by Miles Davis | Vinyl Shop',
      title: 'Kind of Blue',
      artist: 'Miles Davis',
      fields: [
        { term: 'Year', value: '1959' },
        { term: 'Label', value: 'Columbia' },
        { term: 'Style', value: 'Jazz' },
        { term: 'Format', value: 'LP' },
        { term: 'Availability', value: 'In stock (3 available)' },
      ],
      price: '€19.90',
      soldOut: false,
    });
  });

  it('shows the price string as the API sent it, without float rounding', async () => {
    const view = await loadRecordView('?id=42', () => Promise.resolve(record({ price: '0.10' })));

    expect(view).toMatchObject({ price: '€0.10' });
  });

  it('shows a record with no stock as sold out', async () => {
    const view = await loadRecordView('?id=42', () => Promise.resolve(record({ stock: 0 })));

    expect(view.kind === 'record' && view.fields).toContainEqual({
      term: 'Availability',
      value: 'Sold out',
    });
    expect(view).toMatchObject({ soldOut: true });
  });

  // Edge case: the last copy can still be bought.
  it('does not take a record with one copy for a sold out one', async () => {
    const view = await loadRecordView('?id=42', () => Promise.resolve(record({ stock: 1 })));

    expect(view.kind === 'record' && view.fields).toContainEqual({
      term: 'Availability',
      value: 'In stock (1 available)',
    });
    expect(view).toMatchObject({ soldOut: false });
  });

  // Edge case: the address can be hand-edited or cut short. The API would answer
  // 400 with a technical message, so the page must not even ask.
  it.each([
    '',
    '?id=',
    '?id=abc',
    '?id=0',
    '?id=-1',
    '?id=1.5',
    '?id=1e3',
    '?id=%2042',
    '?id=42/x',
  ])('shows the not-found state without calling the API for "%s"', async (search) => {
    const fetchRecord = vi.fn(() => Promise.resolve(record()));

    const view = await loadRecordView(search, fetchRecord);

    expect(view).toEqual(notFound);
    expect(fetchRecord).not.toHaveBeenCalled();
  });

  it('shows the not-found state when the API answers 404', async () => {
    const view = await loadRecordView('?id=999', () =>
      Promise.reject(new ApiError(404, 'Not Found', 'Record 999 was not found.')),
    );

    expect(view).toEqual(notFound);
  });

  // Edge case: a server failure must not tell people the record is gone.
  it("shows the API's detail, not the not-found state, for any other error", async () => {
    const view = await loadRecordView('?id=42', () =>
      Promise.reject(new ApiError(500, 'Internal Server Error', 'Something went wrong.')),
    );

    expect(view).toEqual({
      kind: 'error',
      documentTitle: 'Record | Vinyl Shop',
      message: 'Something went wrong.',
    });
  });

  it('shows a generic message when the request did not reach the API', async () => {
    const view = await loadRecordView('?id=42', () =>
      Promise.reject(new TypeError('Failed to fetch')),
    );

    expect(view).toMatchObject({
      kind: 'error',
      message: 'The record could not be loaded. Check your connection and try again.',
    });
  });
});
