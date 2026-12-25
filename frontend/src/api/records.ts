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

/**
 * Every field of one record (`RecordDetailDto` on the server). Its members match
 * the list item's today, but the API keeps them as two contracts, so the detail
 * page uses its own name for the type.
 */
export type RecordDetail = RecordSummary;

/** The API's page envelope. `page` is zero-based. */
export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/** The orders the API offers (docs/api-conventions.md, section 10). The default one has no value. */
export const RECORD_SORTS = ['PRICE_ASC', 'PRICE_DESC', 'YEAR_ASC', 'YEAR_DESC', 'NEWEST'] as const;

export type RecordSort = (typeof RECORD_SORTS)[number];

/**
 * What the shopper asks of the catalogue: what narrows it (docs/api-conventions.md,
 * section 6) and its order. Every filter that is present applies, combined with AND; a
 * missing one means "not filtered".
 */
export interface RecordFilters {
  /** Free text, found in the artist or the title ignoring case and accents. */
  q?: string;
  /** Earliest release year, inclusive. */
  yearFrom?: number;
  /** Latest release year, inclusive. */
  yearTo?: number;
  label?: string;
  style?: string;
  format?: Format;
  /**
   * Not a filter: it never changes which records match. It is here because it goes
   * wherever they go: the form, the address, the links and the request.
   */
  sort?: RecordSort;
}

/** The filter values that exist in the whole catalogue (`FacetsDto` on the server). */
export interface Facets {
  labels: string[];
  styles: string[];
  formats: Format[];
  /** `null` only when the catalogue is empty, like `maxYear`. */
  minYear: number | null;
  maxYear: number | null;
}

export interface ListRecordsParams extends RecordFilters {
  /** Zero-based page number, as the API expects (Task 15). */
  page: number;
  /** Records per page; the API's default (20) when left out. */
  size?: number;
}

/** The filters and the order that are set, as query parameters with the API's names. */
export function filterParams(filters: RecordFilters): URLSearchParams {
  const query = new URLSearchParams();
  for (const name of ['q', 'yearFrom', 'yearTo', 'label', 'style', 'format', 'sort'] as const) {
    const value = filters[name];
    if (value !== undefined) {
      query.set(name, String(value));
    }
  }
  return query;
}

/** `GET /api/records`: one page of the catalogue, searched, filtered and in the order asked for. */
export function listRecords(
  params: ListRecordsParams,
  fetchFn: typeof fetch = fetch,
): Promise<Page<RecordSummary>> {
  const query = new URLSearchParams({ page: String(params.page) });
  if (params.size !== undefined) {
    query.set('size', String(params.size));
  }
  for (const [name, value] of filterParams(params)) {
    query.set(name, value);
  }
  return getJson<Page<RecordSummary>>(`/records?${query.toString()}`, fetchFn);
}

/** `GET /api/records/facets`: the values the filter controls offer. */
export function getFacets(fetchFn: typeof fetch = fetch): Promise<Facets> {
  return getJson<Facets>('/records/facets', fetchFn);
}

/** `GET /api/records/{id}`: one record. Rejects with a 404 `ApiError` when it does not exist. */
export function getRecord(id: number, fetchFn: typeof fetch = fetch): Promise<RecordDetail> {
  return getJson<RecordDetail>(`/records/${String(id)}`, fetchFn);
}
