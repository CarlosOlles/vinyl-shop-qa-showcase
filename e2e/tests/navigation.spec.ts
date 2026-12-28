/**
 * Moving through the catalogue: pages, records, their addresses and the way back, also on
 * a narrow screen with large text.
 *
 * - Layer: UI E2E, `@regression` (nightly).
 * - Risk covered: an address does not lead back to what it showed, so a reload, a
 *   bookmark or a shared link opens the wrong page or record. Back loses the shopper's
 *   place in the list, or another page of it opens halfway down. On a
 *   phone with large text, the page is wider than the screen and has to be scrolled
 *   sideways to read each line.
 * - Why this layer: only a real browser proves the links, the address bar, the reload
 *   and the rendering together. The rules (which page an address asks for, how a record
 *   is shown) are unit tested (catalogue.test.ts, record-detail.test.ts). Only a
 *   browser calculates the layout and has a history with scroll positions: the emulated
 *   DOM of the unit tests has neither, so catalogue-position.dom.test.ts covers only when
 *   the page decides to move.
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

// Found by explore-feature at C7. The list arrives after the page, too late for the browser
// to restore the position itself. Edge cases: the last record, on a phone, is the furthest
// from the top; and the next page is opened from the restored place, at its end.
test(
  'Back returns to the opened record, and the next page starts at the top',
  { tag: '@regression' },
  async ({ page, cataloguePage, recordPage, goBackWithReload }) => {
    await page.setViewportSize({ width: 375, height: 800 });
    await cataloguePage.goto(2);
    await expect(cataloguePage.recordTitles).toHaveCount(20);
    const lastTitle = cataloguePage.recordTitles.last();
    const title = await lastTitle.innerText();
    await lastTitle.getByRole('link').click();
    await expect(recordPage.title).toHaveText(title);

    await goBackWithReload();
    await expect(lastTitle).toHaveText(title);
    await expect(lastTitle).toBeInViewport();

    await cataloguePage.nextPage.click();
    await expect(cataloguePage.pagination).toContainText('Page 3 of 4');
    await expect(cataloguePage.heading).toBeInViewport();
  },
);

/** The part of a DOM element that says whether its content fits inside it. */
interface CardLayout {
  scrollWidth: number;
  clientWidth: number;
  textContent: string;
}

// Found by hand at C7. Text at 200% without losing content is WCAG 1.4.4, and no sideways
// scroll at 320 pixels is WCAG 1.4.10. Edge cases: page 3 has the longest word of a title
// (Disintegration), which alone is wider than a card at 320 pixels, and links to a
// previous and a next page. 305 is what a scrollbar of 15 pixels leaves of 320: with the
// wider letters of Linux, the links of the header did not fit in it (Task 108).
for (const width of [375, 320, 305]) {
  test(
    `the catalogue fits a screen ${String(width)} pixels wide with the text at 200%`,
    { tag: '@regression' },
    async ({ page, context, cataloguePage }) => {
      await page.setViewportSize({ width, height: 800 });
      // The font size of the browser's settings (normally 16), which Playwright cannot set
      // itself. Zoom is not the same: it also makes the window narrower in CSS pixels.
      // https://chromedevtools.github.io/devtools-protocol/tot/Page/#method-setFontSizes
      const browser = await context.newCDPSession(page);
      await browser.send('Page.setFontSizes', { fontSizes: { standard: 32 } });
      await cataloguePage.goto(3);
      await expect(cataloguePage.record('Disintegration').link).toBeVisible();
      // The command is experimental: without this, the test could pass with normal text.
      // Titles are 1.125 times the text.
      await expect(cataloguePage.recordTitles.first()).toHaveCSS('font-size', '36px');

      // Strings here and `CardLayout` below: this project has no DOM types.
      expect(await page.evaluate('window.innerWidth')).toBe(width);
      // Compared with the room for the page, not with `width`: in a visible browser
      // (`--headed`) the vertical scrollbar can take part of the window. Headless hides it.
      const roomForPage = await page.evaluate('document.documentElement.clientWidth');
      expect(await page.evaluate('document.documentElement.scrollWidth')).toBe(roomForPage);
      const cutCards = await cataloguePage.cards.evaluateAll((cards: CardLayout[]) =>
        cards.filter((card) => card.scrollWidth > card.clientWidth).map((card) => card.textContent),
      );
      expect(cutCards).toEqual([]);
    },
  );
}
