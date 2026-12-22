/**
 * Search box of the catalogue.
 *
 * - Layer: UI E2E, `@regression` (nightly).
 * - Risk covered: a shopper without a Spanish keyboard finds nothing, because the
 *   typed text does not reach the API's accent-insensitive search.
 * - Why this layer: one case proves the wiring from the form to the results through
 *   the address bar. The search rules are tested lower down (see the comment below).
 * - Real: everything (packaged frontend, API, PostgreSQL). Mocked: nothing.
 * - Data: the catalogue seed (V3__seed_catalogue.sql), which no test modifies.
 */
import { expect, test } from '../fixtures/index.ts';

// Issue #11, scenario "Search in the browser", reload included. Edge case: the text typed has no
// accent and the artist has one ("Camarón de la Isla"), so a plain comparison finds
// nothing. The other variants (upper case, extra spaces, special characters, empty
// search, no results) are tested against PostgreSQL in the app's RecordSearchTest
// (Task 20), not here.
test(
  'searching without accents finds the accented artist',
  { tag: '@regression' },
  async ({ page, cataloguePage }) => {
    await cataloguePage.goto();

    await cataloguePage.search('camaron');

    await expect(cataloguePage.recordTitles).toHaveText(['La leyenda del tiempo', 'Soy gitano']);
    await expect(cataloguePage.results).toContainText('Camarón de la Isla');
    await expect(page).toHaveURL('/?q=camaron');

    await page.reload();
    await expect(cataloguePage.recordTitles).toHaveText(['La leyenda del tiempo', 'Soy gitano']);
  },
);
