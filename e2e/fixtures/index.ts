/**
 * The `test` every UI test imports instead of Playwright's own: it adds the page
 * objects and the setup through the API
 * (https://playwright.dev/docs/test-fixtures).
 */
import { test as base } from '@playwright/test';
import { CartPage } from '../pages/cart-page.ts';
import { CataloguePage } from '../pages/catalogue-page.ts';
import { RecordPage } from '../pages/record-page.ts';
import { createCart, type Cart, type SeedItem } from './cart-api.ts';

/** Where the frontend keeps the cart id (frontend/src/state/cart-store.ts, `CART_ID_KEY`). */
const CART_ID_KEY = 'vinyl-shop.cartId';

interface Fixtures {
  cataloguePage: CataloguePage;
  recordPage: RecordPage;
  cartPage: CartPage;
  /**
   * Creates a cart through the API and makes it this browser's cart. Call it before
   * opening a page: a page that is already open has read its cart id.
   *
   * There is nothing to clean up: the browser context ends with the test, and the
   * API has no way to delete a cart, which no other test can reach without its id.
   */
  seedCart: (items: readonly SeedItem[]) => Promise<Cart>;
}

export const test = base.extend<Fixtures>({
  cataloguePage: async ({ page }, use) => {
    await use(new CataloguePage(page));
  },
  recordPage: async ({ page }, use) => {
    await use(new RecordPage(page));
  },
  cartPage: async ({ page }, use) => {
    await use(new CartPage(page));
  },
  seedCart: async ({ request, context, baseURL }, use) => {
    await use(async (items) => {
      if (baseURL === undefined) {
        throw new Error('seedCart needs `baseURL` (playwright.config.ts)');
      }
      const cart = await createCart(request, items);
      // Writes localStorage once, without opening a page
      // (https://playwright.dev/docs/api/class-browsercontext#browser-context-set-storage-state).
      // `addInitScript` would write it again on every page load, and hide a shop
      // that forgets or replaces the id.
      await context.setStorageState({
        cookies: [],
        origins: [
          {
            origin: new URL(baseURL).origin,
            localStorage: [{ name: CART_ID_KEY, value: cart.id }],
          },
        ],
      });
      return cart;
    });
  },
});

export { expect } from '@playwright/test';
