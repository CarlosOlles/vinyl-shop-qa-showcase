/**
 * Golden path of the shop: find records, put them in the cart, pay the right total.
 *
 * - Layer: UI E2E, `@smoke` (every pull request).
 * - Risk covered: the pages do not work together. The search form, the filters, the
 *   "Add to cart" buttons, the header count and the cart page each depend on the
 *   others through the address bar, localStorage and the API; if one link breaks,
 *   nobody can buy anything.
 * - Why this layer: only a real browser runs the DOM wiring across three pages. The
 *   rules behind it (search, filters, cart total) are tested lower down, so this is
 *   one flow with one example of each.
 * - Real: everything (packaged frontend, API, PostgreSQL). Mocked: nothing.
 * - Data: the catalogue seed (V3__seed_catalogue.sql), which no test modifies.
 */
import { expect, test } from '../fixtures/index.ts';

test(
  'a shopper searches, filters, adds two records and gets the right total',
  { tag: '@smoke' },
  async ({ cataloguePage, recordPage, cartPage }) => {
    await test.step('search by artist', async () => {
      await cataloguePage.goto();
      await cataloguePage.search('miles davis');
      await expect(cataloguePage.recordTitles).toHaveText([
        'Kind of Blue',
        "Bags' Groove",
        'Miles Davis Volume 1',
        'Bitches Brew',
      ]);
    });

    await test.step('filter by label, keeping the search', async () => {
      // Columbia has records by other artists and Miles Davis has other labels, so
      // this list is right only if the search and the filter both apply.
      await cataloguePage.filterBy({ label: 'Columbia' });
      await expect(cataloguePage.recordTitles).toHaveText(['Kind of Blue', 'Bitches Brew']);
    });

    await test.step('add one record from the catalogue and one from its own page', async () => {
      const kindOfBlue = cataloguePage.record('Kind of Blue');
      await expect(kindOfBlue.price).toHaveText('€24.90');
      await kindOfBlue.addToCart.click();
      // Also makes sure the cart exists before leaving the page.
      await expect(kindOfBlue.status).toHaveText('Added. Copies in your cart: 1.');

      await cataloguePage.record('Bitches Brew').link.click();
      await expect(recordPage.title).toHaveText('Bitches Brew');
      await expect(recordPage.price).toHaveText('€32.00');
      await recordPage.addToCart.click();
      await expect(recordPage.status).toHaveText('Added. Copies in your cart: 1.');
      await expect(recordPage.header.cartLink).toHaveText('Cart (2)');
    });

    await test.step('change a quantity in the cart', async () => {
      await recordPage.header.cartLink.click();
      await expect(cartPage.recordTitles).toHaveText(['Kind of Blue', 'Bitches Brew']);
      await expect(cartPage.total).toHaveText('€56.90');

      await cartPage.line('Kind of Blue').setQuantity(3);

      // 3 x 24.90 = 74.70; 74.70 + 32.00 = 106.70. Written out, not computed: a
      // test that repeats the shop's arithmetic can repeat its mistake.
      await expect(cartPage.line('Kind of Blue').total).toHaveText('€74.70');
      await expect(cartPage.line('Bitches Brew').total).toHaveText('€32.00');
      await expect(cartPage.total).toHaveText('€106.70');
      await expect(cartPage.header.cartLink).toHaveText('Cart (4)');
    });
  },
);
