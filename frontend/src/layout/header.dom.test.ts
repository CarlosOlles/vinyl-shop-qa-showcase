/**
 * Tests of the header's wiring: its place in the page and its cart count.
 *
 * - Pyramid layer: unit, with an emulated DOM (Vitest and jsdom, `npm test`).
 * - Risk covered: the header shows a number that is not the cart's, after a failure or
 *   when Back restores an old page.
 * - Why this layer: it needs a cart that fails to load, or changes while the page is
 *   away. The links and the label are tested without a DOM (header.test.ts); going back
 *   with a real reload in e2e/tests/cart.spec.ts. Playwright cannot check the restore
 *   from memory here: its Back always reloads the page.
 * - Real / mocked: the header, the cart store and the API client are real; `fetch` is a
 *   fake (test-support/fake-api.ts) and jsdom stands in for the browser.
 */
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import {
  CART_ID,
  FakeApi,
  cart,
  cartItem,
  kindOfBlue,
  offline,
  ok,
} from '../../test-support/fake-api';
import { closePage, control, openPage, rememberCart, showAgain } from '../../test-support/page';

const GET_CART = `GET /api/carts/${CART_ID}`;
const twoCopies = ok(cart('39.98', cartItem(kindOfBlue, 2, '39.98')));

let api: FakeApi;

beforeEach(() => {
  api = new FakeApi();
  rememberCart();
});

afterEach(() => {
  closePage(api);
});

function openWithHeader(address: string): Promise<void> {
  return openPage(address, api, async () => {
    const { renderHeader } = await import('./header');
    renderHeader();
  });
}

it('comes before the content, with the current page marked and the cart counted', async () => {
  api.on(GET_CART, twoCopies);

  await openWithHeader('/');

  await vi.waitFor(() => {
    expect(control('Cart (2)').getAttribute('href')).toBe('/cart.html');
  });
  expect(document.body.firstElementChild?.tagName).toBe('HEADER');
  expect(control('Vinyl Shop').getAttribute('href')).toBe('/');
  expect(control('Catalogue').getAttribute('aria-current')).toBe('page');
  expect(control('Cart (2)').hasAttribute('aria-current')).toBe(false);
});

// Edge case: after a failure the old number may be wrong, and 0 certainly is.
it('counts again when restored from memory, and shows no number if that fails', async () => {
  const fiveCopies = ok(cart('99.95', cartItem(kindOfBlue, 5, '99.95')));
  api.on(GET_CART, twoCopies, fiveCopies, offline);
  await openWithHeader('/');
  await vi.waitFor(() => {
    expect(control('Cart (2)')).toBeDefined();
  });

  showAgain(true);
  await vi.waitFor(() => {
    expect(control('Cart (5)')).toBeDefined();
  });

  showAgain(true);
  await vi.waitFor(() => {
    expect(control('Cart')).toBeDefined();
  });
});
