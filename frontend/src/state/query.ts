/**
 * The catalogue's search, filters and order as the address bar holds them. The query
 * string is the only place this state lives, so a reload, a shared link and
 * back/forward all show the same results (D10: no client-side routing). Free of
 * the DOM so it can be unit tested in Node.
 *
 * The page's parameters have the same names as the API's: one vocabulary, and
 * one function (`filterParams`) that writes it.
 */
import { filterParams, RECORD_SORTS, type Format, type RecordFilters } from '../api/records';

const FORMATS: readonly Format[] = ['LP', 'EP', 'SINGLE'];

/**
 * The search, filters and order in a query string. An empty value means "not filtered"
 * (D9), and so does one the API would refuse (`yearFrom=abc`, `format=CD`, `sort=CHEAPEST`): a
 * hand-edited address shows the catalogue instead of an error.
 */
export function filtersFromSearch(search: string): RecordFilters {
  const params = new URLSearchParams(search);
  const read = (name: keyof RecordFilters): string => params.get(name) ?? '';
  const filters: RecordFilters = {};

  const q = read('q').trim();
  if (q !== '') filters.q = q;
  const yearFrom = parseYear(read('yearFrom'));
  if (yearFrom !== null) filters.yearFrom = yearFrom;
  const yearTo = parseYear(read('yearTo'));
  if (yearTo !== null) filters.yearTo = yearTo;
  // Not trimmed: label and style are exact matches of the stored value.
  const label = read('label');
  if (label.trim() !== '') filters.label = label;
  const style = read('style');
  if (style.trim() !== '') filters.style = style;
  const format = FORMATS.find((known) => known === read('format'));
  if (format !== undefined) filters.format = format;
  const sort = RECORD_SORTS.find((known) => known === read('sort'));
  if (sort !== undefined) filters.sort = sort;
  return filters;
}

/** Whether anything narrows the catalogue. An order does not. */
export function hasFilters(filters: RecordFilters): boolean {
  const params = filterParams(filters);
  params.delete('sort');
  return params.size > 0;
}

/**
 * Address of the catalogue with these filters and order. Without `displayPage` (one-based)
 * it is the first page, which is where a changed search, filter or order must lead.
 */
export function catalogueHref(filters: RecordFilters, displayPage?: number): string {
  const params = filterParams(filters);
  if (displayPage !== undefined) {
    params.set('page', String(displayPage));
  }
  return params.size === 0 ? '/' : `/?${params.toString()}`;
}

export interface YearRangeError {
  message: string;
  /** The fields to mark as invalid, in form order. */
  fields: ('yearFrom' | 'yearTo')[];
}

/**
 * Why the two year fields, as typed, cannot be applied, or `null` when they can.
 * Mirrors the API's rule (docs/api-conventions.md, section 6): both bounds are
 * inclusive and optional, and "from" must not be greater than "to".
 */
export function yearRangeError(rawFrom: string, rawTo: string): YearRangeError | null {
  const from = parseYear(rawFrom);
  const to = parseYear(rawTo);
  const fields: YearRangeError['fields'] = [];
  if (from === null && rawFrom.trim() !== '') fields.push('yearFrom');
  if (to === null && rawTo.trim() !== '') fields.push('yearTo');
  if (fields.length > 0) {
    return {
      message: 'Enter years as numbers of up to four digits, for example 1975.',
      fields,
    };
  }
  if (from !== null && to !== null && from > to) {
    return {
      message: `Year from (${String(from)}) must not be greater than year to (${String(to)}).`,
      fields: ['yearFrom', 'yearTo'],
    };
  }
  return null;
}

/** A year of up to four digits, or `null` for anything else, empty included. */
function parseYear(raw: string): number | null {
  const digits = raw.trim();
  return /^\d{1,4}$/.test(digits) ? Number(digits) : null;
}
