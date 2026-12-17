/**
 * The catalogue page's logic, kept free of the DOM so it can be unit tested in
 * Node (vitest.config.ts): which page the address bar asks for, and what to show
 * for each API answer. `catalogue.ts` only turns these views into elements.
 */
import { ApiError } from '../api/client';
import type { Page, RecordSummary } from '../api/records';

/**
 * Largest one-based page the API can be asked for: its zero-based `page` is a
 * 32-bit int (docs/api-conventions.md, section 5), so one more would be a 400.
 */
const MAX_PAGE = 2 ** 31;

/**
 * The one-based page number in a query string (`?page=2` → 2). Anything that is
 * not a whole number from 1 to {@link MAX_PAGE} means page 1, so a hand-edited
 * address shows the catalogue instead of an error.
 */
export function pageFromSearch(search: string): number {
  const raw = new URLSearchParams(search).get('page') ?? '';
  if (!/^[1-9]\d{0,9}$/.test(raw)) {
    return 1;
  }
  const page = Number(raw);
  return page <= MAX_PAGE ? page : 1;
}

/**
 * The one mapping between the page people see (one-based, `/?page=2`) and the
 * API's `page` (zero-based, Spring Data style; Task 15).
 */
export function toApiPage(displayPage: number): number {
  return displayPage - 1;
}

/** Address of a catalogue page; the page number lives in the query string so reload and history keep it. */
function pageHref(displayPage: number): string {
  return `/?page=${String(displayPage)}`;
}

export interface RecordCard {
  id: number;
  href: string;
  title: string;
  artist: string;
  details: string;
  price: string;
  availability: 'In stock' | 'Sold out';
}

export interface Pagination {
  label: string;
  previousHref: string | null;
  nextHref: string | null;
}

export type CatalogueView =
  | { kind: 'list'; summary: string; records: RecordCard[]; pagination: Pagination }
  | { kind: 'empty'; message: string }
  | { kind: 'out-of-range'; message: string; lastPageHref: string }
  | { kind: 'error'; message: string };

/** What to show for a page of the catalogue the API returned. */
export function catalogueView(result: Page<RecordSummary>, displayPage: number): CatalogueView {
  if (result.totalElements === 0) {
    return { kind: 'empty', message: 'There are no records in the catalogue yet.' };
  }
  if (result.content.length === 0) {
    return {
      kind: 'out-of-range',
      message: `Page ${String(displayPage)} does not exist. The catalogue has ${plural(result.totalPages, 'page')}.`,
      lastPageHref: pageHref(result.totalPages),
    };
  }
  return {
    kind: 'list',
    summary: plural(result.totalElements, 'record'),
    records: result.content.map(toCard),
    pagination: {
      label: `Page ${String(displayPage)} of ${String(result.totalPages)}`,
      previousHref: displayPage > 1 ? pageHref(displayPage - 1) : null,
      nextHref: displayPage < result.totalPages ? pageHref(displayPage + 1) : null,
    },
  };
}

/** What to show when the catalogue could not be loaded. */
export function errorView(error: unknown): CatalogueView {
  if (error instanceof ApiError) {
    return { kind: 'error', message: error.detail };
  }
  return {
    kind: 'error',
    message: 'The catalogue could not be loaded. Check your connection and try again.',
  };
}

function toCard(record: RecordSummary): RecordCard {
  return {
    id: record.id,
    href: `/record.html?id=${String(record.id)}`,
    title: record.title,
    artist: record.artist,
    details: [String(record.year), record.label, record.style, record.format].join(' · '),
    // The API sends an exact two-decimal string (section 4); it is shown as is,
    // never parsed into a float. The shop has one currency, the euro.
    price: `€${record.price}`,
    availability: record.stock > 0 ? 'In stock' : 'Sold out',
  };
}

function plural(count: number, noun: string): string {
  return `${String(count)} ${noun}${count === 1 ? '' : 's'}`;
}
