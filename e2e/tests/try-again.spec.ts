/**
 * Recovering from a failed request without reloading the page.
 *
 * - Layer: UI E2E, `@regression` (nightly).
 * - Risk covered: after a short outage the shopper is stuck on an error, because the
 *   "Try again" button does nothing.
 * - Why this layer: the button is unit tested with an emulated DOM and hand-written
 *   answers (catalogue.dom.test.ts). Only here does a real browser request fail, the
 *   button have to be visible and clickable, and the packaged shop recover with the real
 *   API. What the error says is unit tested (catalogue.test.ts).
 * - Real: the packaged frontend, and the API and PostgreSQL behind the second attempt.
 *   Mocked: the first answer of `GET /api/records`, which is cut off, because the
 *   running shop cannot be made to fail on demand.
 */
import { expect, test } from '../fixtures/index.ts';

// Issue #8, scenario "Catalogue page shows an error state when the API fails". Edge
// case: the API answers again while the error is on screen. Found missing in the
// reviews of Tasks 25 and 31.
test(
  'Try again loads the records once the API answers',
  { tag: '@regression' },
  async ({ page, cataloguePage }) => {
    // Only the list, with or without a query string: the filter options
    // (/api/records/facets) are another request.
    const recordList = /\/api\/records(\?|$)/;
    await page.route(recordList, (route) => route.abort());
    await cataloguePage.goto();
    await expect(cataloguePage.results).toContainText(
      'TEMPORARY The catalogue could not be loaded. Check your connection and try again.',
    );
    await expect(cataloguePage.recordTitles).toHaveCount(0);

    await page.unroute(recordList);
    await cataloguePage.tryAgain.click();

    await expect(cataloguePage.record('Kind of Blue').link).toBeVisible();
    await expect(cataloguePage.tryAgain).toBeHidden();
  },
);
