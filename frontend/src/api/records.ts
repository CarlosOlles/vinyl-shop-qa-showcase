/**
 * Catalogue endpoints (`/api/records`). Types mirror the API's JSON exactly
 * (docs/api-conventions.md, sections 2, 4 and 5); pages never see a URL.
 */
import { getJson } from './client';

/** A record's format, as the API spells it (upper case). */
export type Format = 'LP' | 'EP' | 'SINGLE';

/** A record as the catalogue list shows it (`RecordDto` on the server). */
export interface RecordSummary {
  id: number;
  artist: string;
  title: string;
  year: number;
  label: string;
  style: string;
  format: Format;
  /** Decimal string with exactly two decimals (`"19.90"`); never a JSON number. */
  price: string;
  /** Copies in stock; `0` means sold out. */
  stock: number;
}

/** The API's page envelope. `page` is zero-based. */
export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ListRecordsParams {
  /** Zero-based page number, as the API expects (Task 15). */
  page: number;
  /** Records per page; the API's default (20) when left out. */
  size?: number;
}

/** `GET /api/records`: one page of the catalogue, in catalogue order. */
export function listRecords(
  params: ListRecordsParams,
  fetchFn: typeof fetch = fetch,
): Promise<Page<RecordSummary>> {
  const query = new URLSearchParams({ page: String(params.page) });
  if (params.size !== undefined) {
    query.set('size', String(params.size));
  }
  return getJson<Page<RecordSummary>>(`/records?${query.toString()}`, fetchFn);
}
