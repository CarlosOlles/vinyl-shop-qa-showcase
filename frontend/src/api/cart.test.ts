/**
 * Unit tests for the cart functions of the API client.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: a cart action sent with the wrong method, path or body. The
 *   API refuses anything but JSON integers (docs/api-conventions.md, section 2),
 *   so a body built with strings would make every add fail. Or a change on its way that
 *   the browser drops when the shopper leaves the page.
 * - Why this layer: building the request is pure logic; the response shape the
 *   real API returns is pinned by the Pact consumer tests (Task 28).
 * - Real / mocked: the cart functions and `sendJson` are real; `fetch` is a stub
 *   that records the request and returns a canned cart.
 */
import { describe, expect, it } from 'vitest';
import {
  addCartItem,
  applyDiscountCode,
  changeCartItemQuantity,
  createCart,
  getCart,
  removeCartItem,
  removeDiscountCode,
  type Cart,
} from './cart';
import { ApiError } from './client';

const cartId = '3f0b6c1e-8a4d-4f7e-9d2a-5b1c7e9a0d44';
const cart: Cart = {
  id: cartId,
  items: [],
  subtotal: '0.00',
  discountCode: null,
  discountCodeExpired: false,
  discount: '0.00',
  total: '0.00',
};

interface SentRequest {
  method: string;
  url: string;
  contentType: string | null;
  body: unknown;
}

function recordingFetch(seen: SentRequest[]): typeof fetch {
  return (input, init) => {
    seen.push({
      method: init?.method ?? 'GET',
      url: input instanceof Request ? input.url : input.toString(),
      contentType: new Headers(init?.headers).get('Content-Type'),
      body: init?.body ?? null,
    });
    return Promise.resolve(Response.json(cart));
  };
}

describe('cart API functions', () => {
  it('creates a cart with a POST without a body', async () => {
    const seen: SentRequest[] = [];

    expect(await createCart(recordingFetch(seen))).toEqual(cart);

    expect(seen).toEqual([{ method: 'POST', url: '/api/carts', contentType: null, body: null }]);
  });

  it('reads a cart by its id', async () => {
    const seen: SentRequest[] = [];

    expect(await getCart(cartId, recordingFetch(seen))).toEqual(cart);

    expect(seen).toEqual([
      { method: 'GET', url: `/api/carts/${cartId}`, contentType: null, body: null },
    ]);
  });

  it('adds a record with JSON integers in the body', async () => {
    const seen: SentRequest[] = [];

    await addCartItem(cartId, { recordId: 42, quantity: 1 }, recordingFetch(seen));

    expect(seen).toEqual([
      {
        method: 'POST',
        url: `/api/carts/${cartId}/items`,
        contentType: 'application/json',
        body: '{"recordId":42,"quantity":1}',
      },
    ]);
  });

  it('sets the quantity of an item, addressed by its record id', async () => {
    const seen: SentRequest[] = [];

    await changeCartItemQuantity(cartId, 42, 4, recordingFetch(seen));

    expect(seen).toEqual([
      {
        method: 'PUT',
        url: `/api/carts/${cartId}/items/42`,
        contentType: 'application/json',
        body: '{"quantity":4}',
      },
    ]);
  });

  it('removes an item with a DELETE without a body', async () => {
    const seen: SentRequest[] = [];

    await removeCartItem(cartId, 42, recordingFetch(seen));

    expect(seen).toEqual([
      { method: 'DELETE', url: `/api/carts/${cartId}/items/42`, contentType: null, body: null },
    ]);
  });

  it('applies a discount code as it was typed', async () => {
    const seen: SentRequest[] = [];

    await applyDiscountCode(cartId, ' vinyl10 ', recordingFetch(seen));

    expect(seen).toEqual([
      {
        method: 'POST',
        url: `/api/carts/${cartId}/discount-code`,
        contentType: 'application/json',
        body: '{"code":" vinyl10 "}',
      },
    ]);
  });

  it('removes the discount code with a DELETE without a body', async () => {
    const seen: SentRequest[] = [];

    await removeDiscountCode(cartId, recordingFetch(seen));

    expect(seen).toEqual([
      {
        method: 'DELETE',
        url: `/api/carts/${cartId}/discount-code`,
        contentType: null,
        body: null,
      },
    ]);
  });

  // Whether the browser then delivers it is the browser's own behaviour; asking for it is
  // ours. Reading the cart is of no use to a page that is gone.
  it('asks the browser to finish a change, but not a read, when the page closes', async () => {
    const keepalive: (boolean | undefined)[] = [];
    const fetchFn: typeof fetch = (_, init) => {
      keepalive.push(init?.keepalive);
      return Promise.resolve(Response.json(cart));
    };

    await addCartItem(cartId, { recordId: 42, quantity: 1 }, fetchFn);
    await changeCartItemQuantity(cartId, 42, 4, fetchFn);
    await removeCartItem(cartId, 42, fetchFn);
    await applyDiscountCode(cartId, 'VINYL10', fetchFn);
    await removeDiscountCode(cartId, fetchFn);
    await getCart(cartId, fetchFn);

    expect(keepalive).toEqual([true, true, true, true, true, undefined]);
  });

  it('turns an error answer to a change into an ApiError', async () => {
    const fetchFn: typeof fetch = () =>
      Promise.resolve(
        new Response(
          JSON.stringify({ title: 'Not Found', status: 404, detail: 'Cart was not found.' }),
          { status: 404, headers: { 'Content-Type': 'application/problem+json' } },
        ),
      );

    const error = await removeCartItem(cartId, 42, fetchFn).catch((e: unknown) => e);

    expect(error).toBeInstanceOf(ApiError);
    expect(error).toMatchObject({ status: 404, detail: 'Cart was not found.' });
  });
});
