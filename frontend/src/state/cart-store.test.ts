/**
 * Unit tests for the cart store: which cart the browser owns, and what happens
 * to it on every action.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: a shopper loses the cart (a 404 about one item, or a double
 *   click, throws away a cart that still exists) or is stuck with one that does
 *   not (an unknown id in localStorage makes every add fail); a change whose answer
 *   is lost is reported as not made, or repeated; a change still waiting to be sent
 *   is lost without a warning when the shopper leaves the page.
 * - Why this layer: it is logic over the stored id and the API's answers. That a
 *   real browser keeps localStorage between pages is one Playwright case (Task 32).
 * - Real / mocked: the store is real; the API is an in-memory fake that follows
 *   docs/api-conventions.md, section 8 (including the same 404 for an unknown
 *   cart and an item that is not in the cart), and localStorage is a `Map`.
 */
import { describe, expect, it } from 'vitest';
import type { Cart, CartItem } from '../api/cart';
import { ApiError } from '../api/client';
import {
  CART_ID_KEY,
  UnconfirmedChangeError,
  cartItemCount,
  createCartStore,
  type CartApi,
} from './cart-store';

const UNKNOWN_CART_ID = '00000000-0000-4000-8000-00000000dead';
const NEW_CART_ID = '00000000-0000-4000-8000-00000000beef';
const UNKNOWN_RECORD_ID = 999;

/** The cart endpoints over a `Map`; `calls` lists the requests in order. */
class FakeCartApi implements CartApi {
  readonly carts = new Map<string, Map<number, number>>();
  readonly calls: string[] = [];
  /** When set, the next request fails with it. */
  failure: Error | null = null;
  /** When set, the next change is applied but its answer is lost. */
  loseAnswer = false;
  /** Runs while the next request is on its way, before it is answered. */
  onRequest: (() => void) | null = null;

  async createCart(): Promise<Cart> {
    await this.request('create');
    const id = `00000000-0000-4000-8000-${String(this.carts.size + 1).padStart(12, '0')}`;
    this.carts.set(id, new Map());
    return this.cart(id);
  }

  async getCart(id: string): Promise<Cart> {
    await this.request('get');
    return this.cart(id);
  }

  async addCartItem(id: string, item: { recordId: number; quantity: number }): Promise<Cart> {
    await this.request('add');
    const items = this.items(id);
    if (item.recordId === UNKNOWN_RECORD_ID) throw notFound();
    items.set(item.recordId, (items.get(item.recordId) ?? 0) + item.quantity);
    return this.changed(id);
  }

  async changeCartItemQuantity(id: string, recordId: number, quantity: number): Promise<Cart> {
    await this.request('change');
    const items = this.items(id);
    if (!items.has(recordId)) throw notFound();
    items.set(recordId, quantity);
    return this.changed(id);
  }

  async removeCartItem(id: string, recordId: number): Promise<Cart> {
    await this.request('remove');
    if (!this.items(id).delete(recordId)) throw notFound();
    return this.changed(id);
  }

  private async request(name: string): Promise<void> {
    this.calls.push(name);
    await Promise.resolve();
    // Cleared first, so that it can set the one for the request after this.
    const onRequest = this.onRequest;
    this.onRequest = null;
    onRequest?.();
    const failure = this.failure;
    this.failure = null;
    if (failure !== null) throw failure;
  }

  /** The answer to a change that was applied. */
  private changed(id: string): Cart {
    if (this.loseAnswer) {
      this.loseAnswer = false;
      throw new TypeError('Failed to fetch');
    }
    return this.cart(id);
  }

  private items(id: string): Map<number, number> {
    const items = this.carts.get(id);
    if (items === undefined) throw notFound();
    return items;
  }

  private cart(id: string): Cart {
    const items = [...this.items(id)].map(([recordId, quantity]): CartItem => ({
      recordId,
      artist: 'Miles Davis',
      title: 'Kind of Blue',
      price: '1.00',
      quantity,
      lineTotal: `${String(quantity)}.00`,
    }));
    return { id, items, total: `${String(cartItemCount({ id, items, total: '' }))}.00` };
  }
}

/** One answer for "no such cart", "no such item" and "no such record", as in the real API. */
function notFound(): ApiError {
  return new ApiError(404, 'Not Found', 'Not found.');
}

function setup(storedId?: string) {
  const api = new FakeCartApi();
  const stored = new Map<string, string>();
  if (storedId !== undefined) stored.set(CART_ID_KEY, storedId);
  const storage = {
    getItem: (key: string) => stored.get(key) ?? null,
    setItem: (key: string, value: string) => void stored.set(key, value),
    removeItem: (key: string) => void stored.delete(key),
  };
  /** What the page was told, in order: whether some change is still waiting to be sent. */
  const unsent: boolean[] = [];
  const newStore = () =>
    createCartStore(
      api,
      () => storage,
      (hasUnsent) => unsent.push(hasUnsent),
    );
  return { api, stored, newStore, unsent, store: newStore() };
}

function quantities(cart: Cart | null): [number, number][] | null {
  return cart === null ? null : cart.items.map((item) => [item.recordId, item.quantity]);
}

describe('cart store: which cart the browser owns', () => {
  it('has no cart, and asks the API for none, before the first add', async () => {
    const { api, store } = setup();

    expect(await store.load()).toBeNull();
    expect(api.calls).toEqual([]);
  });

  it('creates the cart on the first add and remembers its id', async () => {
    const { stored, store } = setup();

    const cart = await store.add(1);

    expect(quantities(cart)).toEqual([[1, 1]]);
    expect(stored.get(CART_ID_KEY)).toBe(cart.id);
  });

  it('finds the same cart after a reload or on another page', async () => {
    const { api, store, newStore } = setup();
    await store.add(1);
    await store.add(2);
    const before = await store.setQuantity(2, 3);

    // A new store over the same localStorage is what every page load creates.
    expect(await newStore().load()).toEqual(before);
    expect(api.carts.size).toBe(1);
  });

  // Edge case: two quick clicks before the first answer must not create two
  // carts, which would leave one of the records behind in a lost cart.
  it('puts two simultaneous first adds in one cart', async () => {
    const { api, store } = setup();

    await Promise.all([store.add(1), store.add(2)]);

    expect(api.carts.size).toBe(1);
    expect(quantities(await store.load())).toEqual([
      [1, 1],
      [2, 1],
    ]);
  });
});

describe('cart store: a stored cart that no longer exists', () => {
  it('forgets the unknown id on load and shows no cart', async () => {
    const { stored, store } = setup(UNKNOWN_CART_ID);

    expect(await store.load()).toBeNull();
    expect(stored.has(CART_ID_KEY)).toBe(false);
  });

  it('adds the record to a new cart, used from then on', async () => {
    const { api, stored, store } = setup(UNKNOWN_CART_ID);

    const cart = await store.add(1);
    const next = await store.add(2);

    expect(quantities(cart)).toEqual([[1, 1]]);
    expect(next.id).toBe(cart.id);
    expect(stored.get(CART_ID_KEY)).toBe(cart.id);
    expect(api.carts.size).toBe(1);
  });

  it('ends with no cart when changing or removing an item', async () => {
    const changing = setup(UNKNOWN_CART_ID);
    expect(await changing.store.setQuantity(1, 2)).toBeNull();
    expect(changing.stored.has(CART_ID_KEY)).toBe(false);

    const removing = setup(UNKNOWN_CART_ID);
    expect(await removing.store.remove(1)).toBeNull();
    expect(removing.stored.has(CART_ID_KEY)).toBe(false);
  });

  // Edge case: the answer about the old id arrives after another tab has already
  // replaced it; forgetting the id then would throw away the other tab's cart.
  it('keeps a cart that another tab started while the unknown one was being read', async () => {
    const { api, stored, store, newStore } = setup(UNKNOWN_CART_ID);

    const reading = store.load();
    api.onRequest = () => {
      stored.set(CART_ID_KEY, NEW_CART_ID);
      api.carts.set(NEW_CART_ID, new Map([[1, 1]]));
    };
    await reading;

    expect(stored.get(CART_ID_KEY)).toBe(NEW_CART_ID);
    expect(quantities(await newStore().load())).toEqual([[1, 1]]);
  });

  // Edge case: the API answers a malformed id with a 400, not a 404, so a
  // damaged value would otherwise be stuck in localStorage for good.
  it('ignores a stored value that is not a cart id', async () => {
    const { api, store } = setup('not-a-uuid');

    expect(await store.load()).toBeNull();
    expect(api.calls).toEqual([]);
    expect(quantities(await store.add(1))).toEqual([[1, 1]]);
  });
});

describe('cart store: a 404 that is not about the cart', () => {
  // The API answers 404 for an unknown cart and for an item that is not in it.
  // Edge case: two tabs, or a double click on "Remove".
  it('keeps the cart when the item to remove is already gone', async () => {
    const { stored, store } = setup();
    const { id } = await store.add(1);
    await store.add(2);
    await store.remove(2);

    const cart = await store.remove(2);

    expect(cart?.id).toBe(id);
    expect(quantities(cart)).toEqual([[1, 1]]);
    expect(stored.get(CART_ID_KEY)).toBe(id);
  });

  it('answers with the cart as it is when the item to change is gone', async () => {
    const { stored, store } = setup();
    const { id } = await store.add(1);

    expect(quantities(await store.setQuantity(2, 5))).toEqual([[1, 1]]);
    expect(stored.get(CART_ID_KEY)).toBe(id);
  });

  it('keeps the cart and reports the error when the record to add does not exist', async () => {
    const { api, stored, store } = setup();
    const { id } = await store.add(1);

    await expect(store.add(UNKNOWN_RECORD_ID)).rejects.toMatchObject({ status: 404 });

    expect(stored.get(CART_ID_KEY)).toBe(id);
    expect(api.carts.size).toBe(1);
  });
});

describe('cart store: failures', () => {
  it('keeps the cart id when the API fails, and works again afterwards', async () => {
    const { api, stored, store } = setup();
    const { id } = await store.add(1);

    api.failure = new ApiError(500, 'Internal Server Error', 'Something went wrong.');
    await expect(store.load()).rejects.toMatchObject({ status: 500 });
    api.failure = new TypeError('Failed to fetch');
    await expect(store.remove(1)).rejects.toThrow('Failed to fetch');

    expect(stored.get(CART_ID_KEY)).toBe(id);
    expect(quantities(await store.load())).toEqual([[1, 1]]);
  });

  // Edge case: after a timeout nobody knows whether the add was applied, and
  // POST is not idempotent, so a silent retry could add the record twice.
  it('does not repeat an add that failed for another reason than a 404', async () => {
    const { api, store } = setup();
    await store.add(1);
    api.calls.length = 0;

    api.failure = new TypeError('Failed to fetch');
    await expect(store.add(1)).rejects.toThrow('Failed to fetch');

    // Reading the cart is the only thing done about it.
    expect(api.calls).toEqual(['add', 'get']);
  });
});

// To the browser, a request that never arrived and an answer that got lost look the
// same: `fetch` rejects. Only the cart on the server tells what happened.
describe('cart store: a change without an answer', () => {
  it('is a success when the server has the quantity asked for', async () => {
    const { api, store } = setup();
    await store.add(1);

    api.loseAnswer = true;

    expect(quantities(await store.setQuantity(1, 3))).toEqual([[1, 3]]);
  });

  it('is a success when the record to remove is gone', async () => {
    const { api, store } = setup();
    await store.add(1);
    await store.add(2);

    api.loseAnswer = true;

    expect(quantities(await store.remove(1))).toEqual([[2, 1]]);
  });

  it('fails with the cart of the server when the change is not in it', async () => {
    const { api, store } = setup();
    await store.add(1);

    api.failure = new TypeError('Failed to fetch');
    const error: unknown = await store.setQuantity(1, 3).catch((reason: unknown) => reason);

    expect(error).toBeInstanceOf(UnconfirmedChangeError);
    expect(error).toMatchObject({ cart: { items: [{ recordId: 1, quantity: 1 }] } });
  });

  // Edge case: the number of copies cannot prove an add, because another tab may have
  // added one. So the add stays uncertain, but the cart shown everywhere is the real one.
  it('leaves an add uncertain, and still shows the copy that the server saved', async () => {
    const { api, store } = setup();
    await store.add(1);
    const counts: number[] = [];
    store.subscribe((cart) => counts.push(cartItemCount(cart)));

    api.loseAnswer = true;
    const error: unknown = await store.add(1).catch((reason: unknown) => reason);

    expect(error).toBeInstanceOf(UnconfirmedChangeError);
    expect(error).toMatchObject({ cart: { items: [{ recordId: 1, quantity: 2 }] } });
    expect(counts).toEqual([2]);
    expect(quantities(store.lastConfirmed())).toEqual([[1, 2]]);
  });

  it('fails without a cart when the cart cannot be read either', async () => {
    const { api, store } = setup();
    await store.add(1);

    api.loseAnswer = true;
    api.onRequest = () => {
      // The next request is the one that reads the cart.
      api.onRequest = () => {
        api.failure = new TypeError('Failed to fetch');
      };
    };
    const error: unknown = await store.setQuantity(1, 3).catch((reason: unknown) => reason);

    expect(error).toBeInstanceOf(UnconfirmedChangeError);
    expect(error).toHaveProperty('cart', undefined);
    expect(quantities(store.lastConfirmed())).toEqual([[1, 1]]);
  });

  // Edge case: the cart is created by a request of its own. When that one fails, the
  // record was never sent, so nothing about the add is uncertain.
  it('is not uncertain when the cart for the first add could not be created', async () => {
    const { api, store } = setup();

    api.failure = new TypeError('Failed to fetch');
    const error: unknown = await store.add(1).catch((reason: unknown) => reason);

    expect(error).toBeInstanceOf(TypeError);
    expect(api.calls).toEqual(['create']);
  });
});

describe('cart store: changes waiting to be sent', () => {
  it('reports a change that waits for the one before it, until it is sent', async () => {
    const { api, store, unsent } = setup();
    await store.add(1);
    let duringFirst: boolean | undefined;
    let duringSecond: boolean | undefined;

    const first = store.setQuantity(1, 2);
    const second = store.setQuantity(1, 3);
    api.onRequest = () => {
      duringFirst = unsent.at(-1);
    };
    await first;
    api.onRequest = () => {
      duringSecond = unsent.at(-1);
    };
    await second;

    expect(duringFirst).toBe(true);
    expect(duringSecond).toBe(false);
  });

  // Edge case: the first add needs two requests, and leaving after the first one
  // would lose the record.
  it('reports the first add while its cart is being created', async () => {
    const { api, store, unsent } = setup();
    let duringCreate: boolean | undefined;
    api.onRequest = () => {
      duringCreate = unsent.at(-1);
    };

    await store.add(1);

    expect(duringCreate).toBe(true);
    expect(unsent.at(-1)).toBe(false);
  });

  // Edge case: the add was sent, but to a cart that no longer exists.
  it('reports again an add that has to be sent to a new cart', async () => {
    const { api, store, unsent } = setup(UNKNOWN_CART_ID);
    const sent: [string | undefined, boolean | undefined][] = [];
    const record = (): void => {
      sent.push([api.calls.at(-1), unsent.at(-1)]);
      api.onRequest = record;
    };
    api.onRequest = record;

    await store.add(1);

    expect(sent).toEqual([
      ['add', false],
      ['get', true],
      ['create', true],
      ['add', false],
    ]);
  });

  it('stops reporting a change that fails before it is sent', async () => {
    const { api, store, unsent } = setup();

    api.failure = new TypeError('Failed to fetch');
    await expect(store.add(1)).rejects.toThrow('Failed to fetch');

    expect(unsent.at(-1)).toBe(false);
  });

  it('does not report reading the cart', async () => {
    const { store, unsent } = setup(UNKNOWN_CART_ID);

    await store.load();

    expect(unsent).toEqual([]);
  });
});

describe('cart store: the last confirmed cart', () => {
  // Edge case (review of Task 27): quantity 2 -> 5 is applied and 5 -> 6, asked
  // for before the first answer, fails. The page must go back to 5, not to 2.
  it('is the one after the change that succeeded when the next one fails', async () => {
    const { api, store } = setup();
    await store.add(1);
    await store.setQuantity(1, 2);
    // Called after the first change is applied and before the second is sent.
    store.subscribe(() => {
      api.failure = new TypeError('Failed to fetch');
    });

    const results = await Promise.allSettled([store.setQuantity(1, 5), store.setQuantity(1, 6)]);

    expect(results.map((result) => result.status)).toEqual(['fulfilled', 'rejected']);
    expect(quantities(store.lastConfirmed())).toEqual([[1, 5]]);
  });

  it('is no cart before anything was loaded', () => {
    expect(setup().store.lastConfirmed()).toBeNull();
  });
});

describe('cart store: listeners', () => {
  it('tells listeners about the cart after every load and change', async () => {
    const { store } = setup();
    const counts: number[] = [];
    store.subscribe((cart) => counts.push(cartItemCount(cart)));

    await store.load();
    await store.add(1);
    await store.add(2);
    await store.setQuantity(1, 3);
    await store.remove(2);

    expect(counts).toEqual([0, 1, 2, 4, 3]);
  });

  // The header and the cart page both load the cart when cart.html opens.
  it('answers simultaneous loads with one request', async () => {
    const { api, store } = setup();
    await store.add(1);
    api.calls.length = 0;

    const [first, second] = await Promise.all([store.load(), store.load()]);

    expect(first).toEqual(second);
    expect(api.calls).toEqual(['get']);
  });

  it('does not answer a load with one that started before a change', async () => {
    const { store } = setup();
    await store.add(1);

    const [, , after] = await Promise.all([store.load(), store.add(1), store.load()]);

    expect(quantities(after)).toEqual([[1, 2]]);
  });
});

describe('cartItemCount', () => {
  it('counts copies, not lines, and 0 without a cart', async () => {
    const { store } = setup();
    await store.add(1);
    await store.add(2);

    expect(cartItemCount(await store.setQuantity(1, 3))).toBe(4);
    expect(cartItemCount(null)).toBe(0);
  });
});
