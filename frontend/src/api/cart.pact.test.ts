/**
 * Consumer contract tests for the cart functions of the API client.
 *
 * - Pyramid layer: contract, consumer side (Pact JS + Vitest, `npm run test:pact`).
 * - Risk covered: the API stops accepting the requests the cart sends (integers
 *   in the body, the record id in the path) or stops answering every change with
 *   the whole cart and its totals, which the frontend shows without computing
 *   anything; or a refused change (too few copies, a discount code that cannot be
 *   used) no longer says why, which the page shows to the shopper.
 * - Why this layer: unit tests stub the response, so they cannot notice that the
 *   real one changed; an E2E test would, but later and without naming the field.
 * - Real / mocked: the client functions and HTTP are real; the API is the Pact
 *   mock server. The contract written to `pacts/` is replayed against the real
 *   API by the provider verification (Task 29).
 *
 * The server generates cart and record ids, so the contract takes them from the
 * provider state (`cartId`, `recordId`) instead of choosing them; the ids below
 * are only the examples the mock server uses.
 */
import { MatchersV3 } from '@pact-foundation/pact';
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
  type CartItem,
} from './cart';
import {
  acceptJson,
  fetchFrom,
  injectedPath,
  injectedValue,
  money,
  pact,
  problemBody,
  problemHeaders,
} from './pact-setup';

const { boolean, eachLike, integer, regex, string } = MatchersV3;

const cartId = '3f0b6c1e-8a4d-4f7e-9d2a-5b1c7e9a0d44';
const recordId = 42;

const cartPath = injectedPath('/api/carts/${cartId}', `/api/carts/${cartId}`);
const itemsPath = injectedPath('/api/carts/${cartId}/items', `/api/carts/${cartId}/items`);
const itemPath = injectedPath(
  '/api/carts/${cartId}/items/${recordId}',
  `/api/carts/${cartId}/items/${String(recordId)}`,
);

// The format matters: the cart store ignores a stored id that is not a UUID, so
// with any other id the shopper would lose the cart on the next page.
const cartIdLike = regex('^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$', cartId);

/** The members of a cart without a discount code, and how they are matched. */
const noCode = { discountCode: null, discountCodeExpired: false, discount: '0.00' };
// `null` has no matcher: the page takes anything else for a code. The amounts are matched by
// format only, because the page shows them as they are.
const noCodeLike = {
  discountCode: null,
  discountCodeExpired: boolean(noCode.discountCodeExpired),
  discount: money(noCode.discount),
};

const emptyCart: Cart = { id: cartId, items: [], subtotal: '0.00', ...noCode, total: '0.00' };

// An empty list has no matcher: it is matched as it is, so the API must send
// `[]`, not `null` and not a cart that still holds something.
const emptyCartLike = {
  id: cartIdLike,
  items: [],
  subtotal: money(emptyCart.subtotal),
  ...noCodeLike,
  total: money(emptyCart.total),
} satisfies Record<keyof Cart, unknown>;

const item: CartItem = {
  recordId,
  artist: 'Miles Davis',
  title: 'Kind of Blue',
  price: '19.90',
  quantity: 2,
  lineTotal: '39.80',
};
const cartWithItem: Cart = {
  id: cartId,
  items: [item],
  subtotal: '39.80',
  ...noCode,
  total: '39.80',
};

// `satisfies` makes a field added to the client's types fail to compile here
// until the contract covers it.
const cartWithItemLike = {
  id: cartIdLike,
  items: eachLike({
    recordId: integer(item.recordId),
    artist: string(item.artist),
    title: string(item.title),
    price: money(item.price),
    quantity: integer(item.quantity),
    lineTotal: money(item.lineTotal),
  } satisfies Record<keyof CartItem, unknown>),
  subtotal: money(cartWithItem.subtotal),
  ...noCodeLike,
  total: money(cartWithItem.total),
} satisfies Record<keyof Cart, unknown>;

describe('createCart', () => {
  it('creates an empty cart', async () => {
    await pact
      .addInteraction()
      .uponReceiving('a request to create a cart')
      .withRequest('POST', '/api/carts', (request) => {
        request.headers(acceptJson);
      })
      .willRespondWith(201, (response) => {
        response.jsonBody(emptyCartLike);
      })
      .executeTest(async ({ url }) => {
        expect(await createCart(fetchFrom(url))).toEqual(emptyCart);
      });
  });
});

describe('getCart', () => {
  it('gets a cart with its items and total', async () => {
    await pact
      .addInteraction()
      .given('a cart with one record in it exists')
      .uponReceiving('a request for a cart')
      .withRequest('GET', cartPath, (request) => {
        request.headers(acceptJson);
      })
      .willRespondWith(200, (response) => {
        response.jsonBody(cartWithItemLike);
      })
      .executeTest(async ({ url }) => {
        expect(await getCart(cartId, fetchFrom(url))).toEqual(cartWithItem);
      });
  });

  // The one cart id the consumer can choose: there is nothing to create for a
  // cart that does not exist, so no id has to come from the provider state.
  it('gets a 404 with an explanation when the cart does not exist', async () => {
    const unknownId = '00000000-0000-4000-8000-000000000000';
    const detail = `Cart ${unknownId} was not found.`;

    await pact
      .addInteraction()
      .given(`no cart has the id ${unknownId}`)
      .uponReceiving('a request for a cart that does not exist')
      .withRequest('GET', `/api/carts/${unknownId}`, (request) => {
        request.headers(acceptJson);
      })
      .willRespondWith(404, (response) => {
        response.headers(problemHeaders).jsonBody(problemBody('Not Found', detail));
      })
      .executeTest(async ({ url }) => {
        await expect(getCart(unknownId, fetchFrom(url))).rejects.toMatchObject({
          name: 'ApiError',
          status: 404,
          title: 'Not Found',
          detail,
        });
      });
  });
});

describe('addCartItem', () => {
  it('adds a record and gets the whole cart', async () => {
    await pact
      .addInteraction()
      .given('an empty cart exists')
      .given('a record exists')
      .uponReceiving('a request to add a record to a cart')
      .withRequest('POST', itemsPath, (request) => {
        request
          .headers(acceptJson)
          .jsonBody({ recordId: injectedValue('recordId', recordId), quantity: 2 });
      })
      .willRespondWith(200, (response) => {
        response.jsonBody(cartWithItemLike);
      })
      .executeTest(async ({ url }) => {
        expect(await addCartItem(cartId, { recordId, quantity: 2 }, fetchFrom(url))).toEqual(
          cartWithItem,
        );
      });
  });
});

describe('a change above the stock', () => {
  // Edge case: a sold out record, which a page older than the stock can still ask for.
  it('gets a 409 with an explanation when the record to add is sold out', async () => {
    const detail = '"Kind of Blue" is sold out.';

    await pact
      .addInteraction()
      .given('an empty cart exists')
      .given('a record with stock 0 exists')
      .uponReceiving('a request to add a sold out record to a cart')
      .withRequest('POST', itemsPath, (request) => {
        request
          .headers(acceptJson)
          .jsonBody({ recordId: injectedValue('recordId', recordId), quantity: 1 });
      })
      .willRespondWith(409, (response) => {
        response.headers(problemHeaders).jsonBody(problemBody('Conflict', detail));
      })
      .executeTest(async ({ url }) => {
        await expect(
          addCartItem(cartId, { recordId, quantity: 1 }, fetchFrom(url)),
        ).rejects.toMatchObject({ name: 'ApiError', status: 409, title: 'Conflict', detail });
      });
  });

  it('gets a 409 with an explanation when the quantity is above the stock', async () => {
    const detail = 'Only 3 copies of "Kind of Blue" are in stock.';

    await pact
      .addInteraction()
      .given('a cart with 1 copy of a record with stock 3 exists')
      .uponReceiving('a request for more copies of a record than its stock')
      .withRequest('PUT', itemPath, (request) => {
        request.headers(acceptJson).jsonBody({ quantity: 4 });
      })
      .willRespondWith(409, (response) => {
        response.headers(problemHeaders).jsonBody(problemBody('Conflict', detail));
      })
      .executeTest(async ({ url }) => {
        await expect(
          changeCartItemQuantity(cartId, recordId, 4, fetchFrom(url)),
        ).rejects.toMatchObject({ name: 'ApiError', status: 409, title: 'Conflict', detail });
      });
  });
});

describe('changeCartItemQuantity', () => {
  it('sets the quantity of a record and gets the whole cart', async () => {
    await pact
      .addInteraction()
      .given('a cart with one record in it exists')
      .uponReceiving('a request to change the quantity of a record in a cart')
      .withRequest('PUT', itemPath, (request) => {
        request.headers(acceptJson).jsonBody({ quantity: 2 });
      })
      .willRespondWith(200, (response) => {
        response.jsonBody(cartWithItemLike);
      })
      .executeTest(async ({ url }) => {
        expect(await changeCartItemQuantity(cartId, recordId, 2, fetchFrom(url))).toEqual(
          cartWithItem,
        );
      });
  });
});

describe('removeCartItem', () => {
  // Edge case: removing the only record. The answer is the empty cart, not a 204.
  it('takes the last record out and gets the empty cart', async () => {
    await pact
      .addInteraction()
      .given('a cart with one record in it exists')
      .uponReceiving('a request to remove a record from a cart')
      .withRequest('DELETE', itemPath, (request) => {
        request.headers(acceptJson);
      })
      .willRespondWith(200, (response) => {
        response.jsonBody(emptyCartLike);
      })
      .executeTest(async ({ url }) => {
        expect(await removeCartItem(cartId, recordId, fetchFrom(url))).toEqual(emptyCart);
      });
  });
});

describe('the discount code of a cart', () => {
  const codePath = injectedPath(
    '/api/carts/${cartId}/discount-code',
    `/api/carts/${cartId}/discount-code`,
  );

  // The code of the answer has no matcher: the cart store compares it with the one it sent,
  // to know whether a change without an answer was saved.
  it('puts the code in the cart and gets the whole cart', async () => {
    const cartWithCode: Cart = {
      ...cartWithItem,
      discountCode: 'PACT10',
      discount: '3.98',
      total: '35.82',
    };

    await pact
      .addInteraction()
      .given('a cart with one record in it exists')
      .given('the discount code PACT10 exists')
      .uponReceiving('a request to apply a discount code to a cart')
      .withRequest('POST', codePath, (request) => {
        request.headers(acceptJson).jsonBody({ code: 'PACT10' });
      })
      .willRespondWith(200, (response) => {
        response.jsonBody({
          ...cartWithItemLike,
          discountCode: 'PACT10',
          discount: money(cartWithCode.discount),
          total: money(cartWithCode.total),
        } satisfies Record<keyof Cart, unknown>);
      })
      .executeTest(async ({ url }) => {
        expect(await applyDiscountCode(cartId, 'PACT10', fetchFrom(url))).toEqual(cartWithCode);
      });
  });

  // Two different answers for the cart store: after a 404 the cart may be the one missing.
  it('gets a 404 with an explanation when the code does not exist', async () => {
    const detail = 'Discount code PACTNONE was not found.';

    await pact
      .addInteraction()
      .given('an empty cart exists')
      .given('no discount code is called PACTNONE')
      .uponReceiving('a request to apply a discount code that does not exist')
      .withRequest('POST', codePath, (request) => {
        request.headers(acceptJson).jsonBody({ code: 'PACTNONE' });
      })
      .willRespondWith(404, (response) => {
        response.headers(problemHeaders).jsonBody(problemBody('Not Found', detail));
      })
      .executeTest(async ({ url }) => {
        await expect(applyDiscountCode(cartId, 'PACTNONE', fetchFrom(url))).rejects.toMatchObject({
          name: 'ApiError',
          status: 404,
          title: 'Not Found',
          detail,
        });
      });
  });

  it('gets a 409 with an explanation when the code has expired', async () => {
    const detail = 'Discount code PACTOLD has expired.';

    await pact
      .addInteraction()
      .given('an empty cart exists')
      .given('the discount code PACTOLD has expired')
      .uponReceiving('a request to apply a discount code that has expired')
      .withRequest('POST', codePath, (request) => {
        request.headers(acceptJson).jsonBody({ code: 'PACTOLD' });
      })
      .willRespondWith(409, (response) => {
        response.headers(problemHeaders).jsonBody(problemBody('Conflict', detail));
      })
      .executeTest(async ({ url }) => {
        await expect(applyDiscountCode(cartId, 'PACTOLD', fetchFrom(url))).rejects.toMatchObject({
          name: 'ApiError',
          status: 409,
          title: 'Conflict',
          detail,
        });
      });
  });

  it('takes the code out and gets the whole cart without one', async () => {
    await pact
      .addInteraction()
      .given('a cart with one record and a discount code exists')
      .uponReceiving('a request to remove the discount code from a cart')
      .withRequest('DELETE', codePath, (request) => {
        request.headers(acceptJson);
      })
      .willRespondWith(200, (response) => {
        response.jsonBody(cartWithItemLike);
      })
      .executeTest(async ({ url }) => {
        expect(await removeDiscountCode(cartId, fetchFrom(url))).toEqual(cartWithItem);
      });
  });
});
