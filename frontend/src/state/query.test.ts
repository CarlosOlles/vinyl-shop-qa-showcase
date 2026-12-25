/**
 * Unit tests for the mapping between the catalogue's query string, its search
 * and filters, and the filter form.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: a shared or reloaded address showing other results than the
 *   ones it was copied from; an empty search filtering instead of showing the
 *   whole catalogue (D9); a hand-edited address or an impossible year range
 *   sending the API a request it answers with 400; an order getting lost on the way, or
 *   being taken for a filter.
 * - Why this layer: the mapping is pure string and object logic. That the form
 *   is wired to it is tested in `components/filters.dom.test.ts`, with an emulated
 *   DOM; Playwright keeps the cases that need real navigation (`filters.spec.ts`).
 * - Real / mocked: everything is real, nothing is mocked.
 */
import { describe, expect, it } from 'vitest';
import type { RecordFilters } from '../api/records';
import { catalogueHref, filtersFromSearch, hasFilters, yearRangeError } from './query';

const everyFilter: RecordFilters = {
  q: 'davis',
  yearFrom: 1950,
  yearTo: 1960,
  label: 'Columbia',
  style: 'Jazz',
  format: 'LP',
};

describe('filtersFromSearch', () => {
  it('reads the search and every filter from the query string', () => {
    expect(
      filtersFromSearch(
        '?q=davis&yearFrom=1950&yearTo=1960&label=Columbia&style=Jazz&format=LP&page=2',
      ),
    ).toEqual(everyFilter);
  });

  it('has no filters when the query string has none', () => {
    expect(filtersFromSearch('')).toEqual({});
    expect(filtersFromSearch('?page=2')).toEqual({});
  });

  // D9: an empty or blank search is no search; empty filters are the "Any" options.
  it.each(['?q=', '?q=%20%20', '?q=+', '?yearFrom=&yearTo=&label=&style=&format=', '?label=%20'])(
    'treats empty values as not filtered: %s',
    (search) => {
      expect(filtersFromSearch(search)).toEqual({});
    },
  );

  it('drops the spaces around the search term', () => {
    expect(filtersFromSearch('?q=%20miles%20davis%20')).toEqual({ q: 'miles davis' });
  });

  // Edge case: a hand-edited address. The API answers these with 400, so they are
  // ignored, like a malformed page number.
  it.each([
    '?yearFrom=abc',
    '?yearTo=19.5',
    '?yearFrom=-1',
    '?yearTo=1e3',
    '?yearFrom=99999999999',
    '?format=CD',
    '?format=lp',
  ])('ignores a value the API would refuse: %s', (search) => {
    expect(filtersFromSearch(search)).toEqual({});
  });
});

describe('the order in the address', () => {
  it('is read from the query string and written back, next to the filters and the page', () => {
    const query: RecordFilters = { style: 'Jazz', sort: 'PRICE_ASC' };

    expect(filtersFromSearch('?style=Jazz&sort=PRICE_ASC&page=2')).toEqual(query);
    expect(catalogueHref(query, 2)).toBe('/?style=Jazz&sort=PRICE_ASC&page=2');
  });

  // Edge case: the API refuses these except the empty one, also a known order in lower
  // case. Only the order is dropped: the filter next to it still applies.
  it.each(['CHEAPEST', 'price_asc', ''])('is ignored when it is not a known one: "%s"', (sort) => {
    expect(filtersFromSearch(`?style=Jazz&sort=${sort}`)).toEqual({ style: 'Jazz' });
  });
});

describe('hasFilters', () => {
  it('tells a filtered catalogue from the whole one', () => {
    expect(hasFilters({})).toBe(false);
    expect(hasFilters({ style: 'Jazz' })).toBe(true);
  });

  // An order changes no result: with only an order, an empty shop is still an empty shop.
  it('does not count the order as a filter', () => {
    expect(hasFilters({ sort: 'NEWEST' })).toBe(false);
    expect(hasFilters({ sort: 'NEWEST', style: 'Jazz' })).toBe(true);
  });
});

describe('catalogueHref', () => {
  it('is the plain catalogue address without filters', () => {
    expect(catalogueHref({})).toBe('/');
  });

  // Leaving the page out is what resets a changed filter to the first page.
  it('carries only the filters that are set, and no page unless one is given', () => {
    expect(catalogueHref({ q: 'davis', yearTo: 1960 })).toBe('/?q=davis&yearTo=1960');
  });

  it('keeps the filters in the address of another page', () => {
    expect(catalogueHref({ style: 'Jazz' }, 3)).toBe('/?style=Jazz&page=3');
  });

  // Reload and sharing: what was written to the address must be read back the same.
  it.each<RecordFilters>([
    everyFilter,
    { q: '100% + Camarón & "más"' },
    { label: 'A&M', style: 'R&B/Soul' },
  ])('round-trips through the query string: %j', (filters) => {
    const { search } = new URL(catalogueHref(filters, 2), 'http://shop.test');

    expect(filtersFromSearch(search)).toEqual(filters);
  });
});

describe('yearRangeError', () => {
  it.each([
    ['', ''],
    ['1950', ''],
    ['', '1960'],
    ['1950', '1960'],
    // Equal bounds are a valid one-year range (docs/api-conventions.md, section 6).
    ['1959', '1959'],
    [' 1950 ', '1960'],
  ])('accepts from "%s" to "%s"', (from, to) => {
    expect(yearRangeError(from, to)).toBeNull();
  });

  it('rejects a range in the wrong order, naming both years as the API does', () => {
    expect(yearRangeError('1990', '1980')).toEqual({
      message: 'Year from (1990) must not be greater than year to (1980).',
      fields: ['yearFrom', 'yearTo'],
    });
  });

  it('rejects a value that is not a year, pointing at the wrong field only', () => {
    expect(yearRangeError('abc', '1980')).toEqual({
      message: 'Enter years as numbers of up to four digits, for example 1975.',
      fields: ['yearFrom'],
    });
    expect(yearRangeError('1970', '19800')?.fields).toEqual(['yearTo']);
    expect(yearRangeError('-1', '1.5')?.fields).toEqual(['yearFrom', 'yearTo']);
  });
});
