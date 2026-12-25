/**
 * The record detail page's logic, kept free of the DOM so it can be unit tested
 * in Node (vitest.config.ts): which record the address bar asks for, and what to
 * show for each API answer. `record-detail.ts` only turns these views into elements.
 */
import { ApiError } from '../api/client';
import { getRecord, type RecordDetail } from '../api/records';
import { formatPrice } from '../shared/price';

export type RecordView =
  | {
      kind: 'record';
      id: number;
      documentTitle: string;
      title: string;
      artist: string;
      fields: { term: string; value: string }[];
      price: string;
      soldOut: boolean;
    }
  | { kind: 'not-found'; documentTitle: string; message: string }
  | { kind: 'error'; documentTitle: string; message: string };

/**
 * The record id in a query string (`?id=42` → 42), or `null` when it is missing
 * or cannot be a record id: ids are whole numbers from 1, and one beyond
 * JavaScript's exact integers would be rounded to a different record's id.
 */
export function recordIdFromSearch(search: string): number | null {
  const raw = new URLSearchParams(search).get('id') ?? '';
  const id = Number(raw);
  return /^[1-9]\d*$/.test(raw) && Number.isSafeInteger(id) ? id : null;
}

/** Loads the record the query string names and decides what to show; never rejects. */
export async function loadRecordView(
  search: string,
  fetchRecord: (id: number) => Promise<RecordDetail> = getRecord,
): Promise<RecordView> {
  const id = recordIdFromSearch(search);
  if (id === null) {
    return notFoundView();
  }
  try {
    return recordView(await fetchRecord(id));
  } catch (error: unknown) {
    return error instanceof ApiError && error.status === 404 ? notFoundView() : errorView(error);
  }
}

function recordView(record: RecordDetail): RecordView {
  const soldOut = record.stock === 0;
  return {
    kind: 'record',
    id: record.id,
    documentTitle: `${record.title} by ${record.artist} | Vinyl Shop`,
    title: record.title,
    artist: record.artist,
    fields: [
      { term: 'Year', value: String(record.year) },
      { term: 'Label', value: record.label },
      { term: 'Style', value: record.style },
      { term: 'Format', value: record.format },
      {
        term: 'Availability',
        value: soldOut ? 'Sold out' : `In stock (${String(record.stock)} available)`,
      },
    ],
    price: formatPrice(record.price),
    soldOut,
  };
}

function notFoundView(): RecordView {
  return {
    kind: 'not-found',
    documentTitle: 'Record not found | Vinyl Shop',
    message: 'We could not find this record. It may have been removed, or the link may be wrong.',
  };
}

function errorView(error: unknown): RecordView {
  return {
    kind: 'error',
    documentTitle: 'Record | Vinyl Shop',
    message:
      error instanceof ApiError
        ? error.detail
        : 'The record could not be loaded. Check your connection and try again.',
  };
}
