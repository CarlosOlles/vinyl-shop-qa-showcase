/**
 * A cart prepared through the API is the cart the shop shows.
 *
 * - Layer: UI E2E, `@regression` (nightly).
 * - Risk covered: a returning shopper finds an empty cart, because the page no
 *   longer reads the stored cart id when it opens. It also guards the `seedCart`
 *   fixture: the tests that start from it would otherwise all fail with misleading
 *   messages if the storage key changed.
 * - Why this layer: it needs a real localStorage, filled before the page loads. The
 *   store's rules are unit tested with a fake one (cart-store.test.ts).
 * - Real: everything (packaged frontend, API, PostgreSQL). Mocked: nothing; only the
 *   setup skips the UI.
 */
import { expect, test } from '../fixtures/index.ts';

test(
  'a cart stored in an earlier visit is shown on opening the cart page',
  { tag: '@regression' },
  async ({ seedCart, cartPage }) => {
    await seedCart([
      { title: 'Blue Train', quantity: 2 },
      { title: 'Kid A', quantity: 1 },
    ]);

    await cartPage.goto();

    await expect(cartPage.recordTitles).toHaveText(['Blue Train', 'Kid A']);
    await expect(cartPage.line('Blue Train').quantity).toHaveValue('2');
    await expect(cartPage.line('Kid A').quantity).toHaveValue('1');
    // 2 x 29.90 + 29.50
    await expect(cartPage.total).toHaveText('€89.30');
    await expect(cartPage.header.cartLink).toHaveText('Cart (3)');
  },
);
