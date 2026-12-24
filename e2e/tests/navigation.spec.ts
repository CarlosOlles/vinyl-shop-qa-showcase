/**
 * Moving through the catalogue: pages, records and their addresses.
 *
 * - Layer: UI E2E, `@regression` (nightly).
 * - Risk covered: an address does not lead back to what it showed, so a reload, a
 *   bookmark or a shared link opens the wrong page or record.
 * - Why this layer: only a real browser proves the links, the address bar, the reload
 *   and the rendering together. The rules (which page an address asks for, how a record
 *   is shown) are unit tested (catalogue.test.ts, record-detail.test.ts).
 * - Real: everything (packaged frontend, API, PostgreSQL). Mocked: nothing.
 * - Data: the catalogue seed (V3__seed_catalogue.sql), which no test modifies.
 */
import { expect, test } from '../fixtures/index.ts';
import { RecordPage } from '../pages/record-page.ts';

// Issue #8, scenario "Catalogue page in the browser keeps the page on reload". Edge case:
// people count pages from 1 and the API from 0, so an address that says 2 must show the
// 21st record first. The catalogue has 66 records, 20 to a page.
test(
  'reloading page 2 of the catalogue shows the same records',
  { tag: '@regression' },
  async ({ page, cataloguePage }) => {
    await cataloguePage.goto();
    await cataloguePage.nextPage.click();

    await expect(page).toHaveURL('/?page=2');
    await expect(cataloguePage.pagination).toContainText('Page 2 of 4');
    await expect(cataloguePage.recordTitles.first()).toHaveText('Chet Baker Sings');
    await expect(cataloguePage.recordTitles).toHaveCount(20);
    const titles = await cataloguePage.recordTitles.allTextContents();

    await page.reload();
    await expect(page).toHaveURL('/?page=2');
    await expect(cataloguePage.pagination).toContainText('Page 2 of 4');
    await expect(cataloguePage.recordTitles).toHaveText(titles);
  },
);

// Issue #9, scenarios "Detail page reached from the catalogue" and "Deep link and reload",
// one case for both, as the issue asks. Edge case: the address is opened in a new tab,
// with no visit to the catalogue behind it, as a shared link would be.
test(
  'a record opens from the catalogue and from its own address, and survives a reload',
  { tag: '@regression' },
  async ({ page, context, cataloguePage, recordPage }) => {
    await cataloguePage.goto();
    await cataloguePage.record('Maiden Voyage').link.click();
    await expect(recordPage.title).toHaveText('Maiden Voyage');
    await expect(recordPage.price).toHaveText('€24.00');
    await expect(recordPage.content).toContainText('Herbie Hancock');
    await expect(recordPage.fields).toHaveText([
      '1965',
      'Blue Note',
      'Jazz',
      'LP',
      'In stock (7 available)',
    ]);
    await expect(page).toHaveURL(/\/record\.html\?id=\d+$/);

    const newTab = await context.newPage();
    const sharedRecord = new RecordPage(newTab);
    await newTab.goto(page.url());
    await expect(sharedRecord.title).toHaveText('Maiden Voyage');

    await newTab.reload();
    await expect(sharedRecord.title).toHaveText('Maiden Voyage');
    await expect(sharedRecord.price).toHaveText('€24.00');
  },
);
