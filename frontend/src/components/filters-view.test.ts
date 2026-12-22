/**
 * Unit tests for what the filter controls offer.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: a control showing "Any" while its filter is applied, because
 *   the active value is not among the options; wrong or meaningless year limits.
 * - Why this layer: choosing the options is pure logic. The form built from it
 *   (`filters.ts`) is checked in the browser and by Playwright (Tasks 31-32).
 * - Real / mocked: everything is real, nothing is mocked.
 */
import { describe, expect, it } from 'vitest';
import { optionValues, yearLimitsHint } from './filters-view';

describe('optionValues', () => {
  it('offers the values of the catalogue, in the order the API sent them', () => {
    expect(optionValues(['Blues', 'Jazz'], undefined)).toEqual(['Blues', 'Jazz']);
    expect(optionValues(['Blues', 'Jazz'], 'Jazz')).toEqual(['Blues', 'Jazz']);
  });

  // Edge case: an old shared link names a label no record has any more, or the
  // facets have not arrived yet; the control must still show the active filter.
  it('adds the active value when the catalogue does not have it', () => {
    expect(optionValues(['Blues', 'Jazz'], 'Ska')).toEqual(['Ska', 'Blues', 'Jazz']);
    expect(optionValues([], 'Ska')).toEqual(['Ska']);
  });
});

describe('yearLimitsHint', () => {
  it('names the first and last year of the catalogue', () => {
    expect(yearLimitsHint({ minYear: 1954, maxYear: 2018 })).toBe(
      'Release years in the catalogue: 1954 to 2018.',
    );
  });

  it('says nothing when the catalogue is empty and has no years', () => {
    expect(yearLimitsHint({ minYear: null, maxYear: null })).toBe('');
  });
});
