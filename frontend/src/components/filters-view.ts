/**
 * What the filter controls offer, kept free of the DOM so it can be unit tested
 * in Node (vitest.config.ts). `filters.ts` turns it into form controls.
 */
import type { Facets, RecordSort } from '../api/records';

/**
 * The orders as the shopper reads them, in the order they are offered. "Arrivals", because
 * the newest in the shop is not the one with the latest release year.
 */
export const SORT_LABELS: Readonly<Record<RecordSort, string>> = {
  PRICE_ASC: 'Price: low to high',
  PRICE_DESC: 'Price: high to low',
  YEAR_ASC: 'Year: old to new',
  YEAR_DESC: 'Year: new to old',
  NEWEST: 'Newest arrivals first',
};

/**
 * The options of a filter: the catalogue's values, preceded by the active one
 * when it is not among them (an old shared link, or facets that have not
 * arrived), so the control never shows "Any" while a filter applies.
 */
export function optionValues(available: readonly string[], active: string | undefined): string[] {
  return active === undefined || available.includes(active)
    ? [...available]
    : [active, ...available];
}

/** The catalogue's first and last release year as a hint; empty when it has no records. */
export function yearLimitsHint({ minYear, maxYear }: Pick<Facets, 'minYear' | 'maxYear'>): string {
  return minYear === null || maxYear === null
    ? ''
    : `Release years in the catalogue: ${String(minYear)} to ${String(maxYear)}.`;
}
