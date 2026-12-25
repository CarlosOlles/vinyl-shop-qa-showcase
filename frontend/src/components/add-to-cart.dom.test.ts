/**
 * Tests of the "Add to cart" button's wiring when things go wrong or go fast.
 *
 * - Pyramid layer: unit, with an emulated DOM (Vitest and jsdom, `npm test`).
 * - Risk covered: the shopper believes a record is in the cart when it is not, or adds it
 *   twice because the page said that a saved add had failed; after an add refused for lack
 *   of stock, does not learn why or sees the count of an old cart; quick clicks are lost
 *   or start two carts.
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
  control,
  openPage,
  rememberCart,
  shownAsErrors,
} from '../../test-support/page';

const ADD = 'Add to cart: Kind of Blue';
const POST_ITEM = `POST /api/carts/${CART_ID}/items`;
const GET_CART = `GET /api/carts/${CART_ID}`;
const oneCopy = ok(cart('19.99', cartItem(kindOfBlue, 1, '19.99')));
const twoCopies = ok(cart('39.98', cartItem(kindOfBlue, 2, '39.98')));

let api: FakeApi;

beforeEach(() => {
  api = new FakeApi();
});

afterEach(() => {
  closePage(api);
});

function openWithButton(withHeader = false): Promise<void> {
  return openPage('/', api, async () => {
    const { addToCart } = await import('./add-to-cart');
    const { renderHeader } = await import('../layout/header');
    if (withHeader) renderHeader();
    document.querySelector('main')?.append(...addToCart(kindOfBlue.id, kindOfBlue.title));
  });
}

it('says why a record was not added, and forgets the error on the next click', async () => {
  rememberCart();
  api
    .on(POST_ITEM, offline, problem(400, 'The cart is full.'), oneCopy)
    .on(GET_CART, ok(cart('0.00')));
  await openWithButton();

  click(ADD);
  await vi.waitFor(() => {
    expect(announced('status')).toEqual([
      'The connection failed, so it is not certain that the record was added. Copies in your cart now: 0.',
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

// Edge case: the shop saved the add but its answer got lost. A shopper told that it
// failed would click again and get two copies.
it('shows the copies in the cart when the answer to an add is lost', async () => {
  rememberCart();
  api.on(POST_ITEM, offline).on(GET_CART, twoCopies);
  await openWithButton();

  click(ADD);

  const uncertain =
    'The connection failed, so it is not certain that the record was added. Copies in your cart now: 2.';
  await vi.waitFor(() => {
    expect(announced('status')).toEqual([uncertain]);
  });
  expect(shownAsErrors()).toEqual([uncertain]);
  expect(api.changes()).toEqual([`${POST_ITEM} {"recordId":42,"quantity":1}`]);
});

// Edge case: another tab has put all the copies in the cart since this page read it. The
// title is HTML: as markup, the image would run its `onerror`.
it('says why the shop refused an add and counts the copies the cart really has', async () => {
  const refusal = 'Only 3 copies of "<img src="x" onerror="alert(1)">" are in stock.';
  rememberCart();
  api
    .on(GET_CART, oneCopy, ok(cart('59.97', cartItem(kindOfBlue, 3, '59.97'))))
    .on(POST_ITEM, problem(409, refusal));
  await openWithButton(true);
  await vi.waitFor(() => {
    expect(control('Cart (1)')).toBeDefined();
  });

  click(ADD);

  await vi.waitFor(() => {
    expect(announced('status')).toEqual([refusal]);
  });
  expect(shownAsErrors()).toEqual([refusal]);
  expect(document.querySelector('main img')).toBeNull();
  expect(control('Cart (3)')).toBeDefined();
  expect(api.changes()).toHaveLength(1);
});

it('sends the shopper to the cart when it cannot be read either', async () => {
  rememberCart();
  api.on(POST_ITEM, offline).on(GET_CART, offline);
  await openWithButton();

  click(ADD);

  await vi.waitFor(() => {
    expect(announced('status')).toEqual([
      'The connection failed, so it is not certain that the record was added. Look at your cart before you add it again.',
    ]);
  });
});

// Edge case: only the request that creates the cart failed, so the record was never sent
// and the page can say so.
it('says that the record was not added when its new cart could not be created', async () => {
  api.on('POST /api/carts', offline);
  await openWithButton();

  click(ADD);

  await vi.waitFor(() => {
    expect(announced('status')).toEqual([
      'The record could not be added. Check your connection and try again.',
    ]);
  });
  expect(api.requests).toEqual(['POST /api/carts']);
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
