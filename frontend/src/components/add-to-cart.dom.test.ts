/**
 * Tests of the "Add to cart" button's wiring when things go wrong or go fast.
 *
 * - Pyramid layer: unit, with an emulated DOM (Vitest and jsdom, `npm test`).
 * - Risk covered: the shopper believes a record is in the cart when it is not; quick
 *   clicks are lost or start two carts.
 * - Why this layer: it needs an API that fails or is slow on demand. The simple case is
 *   covered with the pages that use the button (catalogue.dom.test.ts,
 *   record-detail.dom.test.ts), and with the real API in e2e/tests/cart.spec.ts.
 * - Real / mocked: the button, the cart store and the API client are real; `fetch` is a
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
  problem,
} from '../../test-support/fake-api';
import {
  announced,
  click,
  closePage,
  openPage,
  rememberCart,
  shownAsErrors,
} from '../../test-support/page';

const ADD = 'Add to cart: Kind of Blue';
const POST_ITEM = `POST /api/carts/${CART_ID}/items`;
const oneCopy = ok(cart('19.99', cartItem(kindOfBlue, 1, '19.99')));
const twoCopies = ok(cart('39.98', cartItem(kindOfBlue, 2, '39.98')));

let api: FakeApi;

beforeEach(() => {
  api = new FakeApi();
});

afterEach(() => {
  closePage(api);
});

function openWithButton(): Promise<void> {
  return openPage('/', api, async () => {
    const { addToCart } = await import('./add-to-cart');
    document.querySelector('main')?.append(...addToCart(kindOfBlue.id, kindOfBlue.title));
  });
}

it('says why a record was not added, and forgets the error on the next click', async () => {
  rememberCart();
  api.on(POST_ITEM, offline, problem(400, 'The cart is full.'), oneCopy);
  await openWithButton();

  click(ADD);
  await vi.waitFor(() => {
    expect(announced('status')).toEqual([
      'The record could not be added. Check your connection and try again.',
    ]);
  });

  expect(shownAsErrors()).toHaveLength(1);

  click(ADD);
  expect(announced('status')).toEqual(['Adding…']);
  expect(shownAsErrors()).toEqual([]);
  await vi.waitFor(() => {
    expect(announced('status')).toEqual(['The cart is full.']);
  });

  click(ADD);
  await vi.waitFor(() => {
    expect(announced('status')).toEqual(['Added. Copies in your cart: 1.']);
  });
});

it('adds one copy for each quick click, all to the same new cart', async () => {
  api.on('POST /api/carts', ok(cart('0.00'))).on(POST_ITEM, oneCopy, twoCopies);
  await openWithButton();

  click(ADD);
  click(ADD, 2);

  await vi.waitFor(() => {
    expect(announced('status')).toEqual(['Added. Copies in your cart: 2.']);
  });
  const addOne = `${POST_ITEM} {"recordId":42,"quantity":1}`;
  expect(api.requests).toEqual(['POST /api/carts', addOne, addOne]);
});
