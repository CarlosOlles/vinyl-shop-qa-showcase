/**
 * Unit tests for the cart store: which cart the browser owns, and what happens
 * to it on every action.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: a shopper loses the cart (a 404 about one item, or a double
 *   click, throws away a cart that still exists) or is stuck with one that does
 *   not (an unknown id in localStorage makes every add fail); a change whose answer
 *   is lost is reported as not made, or repeated; a change still waiting to be sent
 *   is lost without a warning when the shopper leaves the page; the next page shows
 *   the cart from before a change that was still on its way; a change refused for lack of
 *   stock leaves the count of an old cart, or makes the next page wait for it; a discount
 *   code is lost, or a refused one passes for an applied one.
 * - Why this layer: it is logic over the stored id and the API's answers. That a
 *   real browser keeps localStorage between pages is one Playwright case (Task 32).
 * - Real / mocked: the store is real; the API is an in-memory fake that follows
 *   docs/api-conventions.md, section 8 (including the same 404 for an unknown
 *   cart and an item that is not in the cart), localStorage is a `Map`, and the clock
 *   is a fake one where the store waits.
 */
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import type { Cart, CartItem } from '../api/cart';
import { ApiError } from '../api/client';
import {
  CART_ID_KEY,
  SENT_CHANGE_LIMIT_MS,
  UnconfirmedChangeError,
  cartItemCount,
  createCartStore,
  type CartApi,
  type CartStore,
} from './cart-store';

const UNKNOWN_CART_ID = '00000000-0000-4000-8000-00000000dead';
const NEW_CART_ID = '00000000-0000-4000-8000-00000000beef';
const UNKNOWN_RECORD_ID = 999;

/** The cart endpoints over a `Map`; `calls` lists the requests in order. */
class FakeCartApi implements CartApi {
  readonly carts = new Map<string, Map<number, number>>();
  /** The discount code of each cart that has one. */
  readonly codes = new Map<string, string>();
  readonly calls: string[] = [];
  /** Copies in stock by record. A record that is not here never runs out. */
  readonly stock = new Map<number, number>();
  /** When set, the next request fails with it. */
  failure: Error | null = null;
  /** When set, the next change is applied but its answer is lost. */
  loseAnswer = false;
  /** When set, the next change is sent and never answered, as when its page closes. */
  leavePage = false;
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
    const copies = (items.get(item.recordId) ?? 0) + item.quantity;
    this.checkStock(items, item.recordId, copies);
    items.set(item.recordId, copies);
    return this.changed(id);
  }

  async changeCartItemQuantity(id: string, recordId: number, quantity: number): Promise<Cart> {
    await this.request('change');
    const items = this.items(id);
    if (!items.has(recordId)) throw notFound();
    this.checkStock(items, recordId, quantity);
    items.set(recordId, quantity);
    return this.changed(id);
  }

  async removeCartItem(id: string, recordId: number): Promise<Cart> {
    await this.request('remove');
    if (!this.items(id).delete(recordId)) throw notFound();
    return this.changed(id);
  }

  /** The rules of the API (docs/api-conventions.md, section 10, "Discount codes"). */
  async applyDiscountCode(id: string, typed: string): Promise<Cart> {
    await this.request('apply code');
    this.items(id);
    const code = typed.trim().toUpperCase();
    if (code === 'SUMMER10') throw new ApiError(409, 'Conflict', 'SUMMER10 has expired.');
    if (!['VINYL10', 'VINYL15'].includes(code)) throw notFound();
    this.codes.set(id, code);
    return this.changed(id);
  }

  async removeDiscountCode(id: string): Promise<Cart> {
    await this.request('remove code');
    this.items(id);
    if (!this.codes.delete(id)) throw notFound();
    return this.changed(id);
  }

  async getRecord(recordId: number): Promise<{ stock: number }> {
    await this.request('record');
    return { stock: this.stock.get(recordId) ?? Infinity };
  }

  /** The rule of the API (docs/api-conventions.md, section 10, "Not enough stock"). */
  private checkStock(items: Map<number, number>, recordId: number, copies: number): void {
    const stock = this.stock.get(recordId) ?? Infinity;
    if (copies > stock && copies > (items.get(recordId) ?? 0)) throw notEnoughStock(stock);
  }

  private async request(name: string): Promise<void> {
    this.calls.push(name);
    if (this.leavePage && !['create', 'get', 'record'].includes(name)) {
      this.leavePage = false;
      return new Promise(() => undefined);
    }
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
    const copies = items.reduce((count, item) => count + item.quantity, 0);
    const subtotal = `${String(copies)}.00`;
    return {
      id,
      items,
      subtotal,
      discountCode: this.codes.get(id) ?? null,
      discountCodeExpired: false,
      // The store passes the amounts on without looking at them.
      discount: '0.00',
      total: subtotal,
    };
  }
}

/** One answer for "no such cart", "no such item" and "no such record", as in the real API. */
function notFound(): ApiError {
  return new ApiError(404, 'Not Found', 'Not found.');
}

function notEnoughStock(stock: number): ApiError {
  return new ApiError(
    409,
    'Conflict',
    `Only ${String(stock)} copies of "Kind of Blue" are in stock.`,
  );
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

// Every page has its own store, so the next page only knows what the browser kept. Here a
// change is sent and its page never gets the answer; the test decides when the shop
// saves it, always after the next page has read the old cart.
describe('cart store: the page after one that was left with a change on its way', () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  /** A cart with one copy of record 1, and a page that has shown it. */
  async function shopWithOneCopy() {
    const shop = setup();
    const { id } = await shop.store.add(1);
    const items = shop.api.carts.get(id) ?? new Map<number, number>();
    shop.api.calls.length = 0;
    return { ...shop, items };
  }

  /** Lets the requests that are due be answered, without moving the clock. */
  const settle = () => vi.advanceTimersByTimeAsync(0);

  it.each<{
    name: string;
    change: (store: CartStore) => Promise<unknown>;
    save: (items: Map<number, number>) => void;
    expected: [number, number][];
  }>([
    {
      name: 'a quantity',
      change: (store) => store.setQuantity(1, 4),
      save: (items) => items.set(1, 4),
      expected: [[1, 4]],
    },
    {
      name: 'a removal',
      change: (store) => store.remove(1),
      save: (items) => items.delete(1),
      expected: [],
    },
    {
      name: 'an add of a new record',
      change: (store) => store.add(2),
      save: (items) => items.set(2, 1),
      expected: [
        [1, 1],
        [2, 1],
      ],
    },
    {
      name: 'an add of a record already in the cart',
      change: (store) => store.add(1),
      save: (items) => items.set(1, 2),
      expected: [[1, 2]],
    },
  ])('shows the cart with $name that is saved late', async ({ change, save, expected }) => {
    const { api, items, store, newStore } = await shopWithOneCopy();
    api.leavePage = true;
    void change(store);
    await settle();

    const nextPage = newStore();
    const shown: (Cart | null)[] = [];
    nextPage.subscribe((cart) => shown.push(cart));
    const loading = nextPage.load();
    await settle();
    // The next page has read the cart, and the change was not in it.
    expect(api.calls.at(-1)).toBe('get');
    save(items);
    await vi.advanceTimersByTimeAsync(1_000);

    expect(shown.map(quantities)).toEqual([expected]);
    expect(quantities(await loading)).toEqual(expected);
  });

  // Edge case: the first add of all. The cart is new, so its old quantity is known to be 0.
  it('shows the first record when the cart is still empty at first', async () => {
    const { api, store, newStore } = setup();
    api.leavePage = true;
    void store.add(1);
    await settle();

    const loading = newStore().load();
    await settle();
    [...api.carts.values()][0]?.set(1, 1);
    await vi.advanceTimersByTimeAsync(1_000);

    expect(quantities(await loading)).toEqual([[1, 1]]);
  });

  // Edge case: the shopper clicks through two pages while the shop is still saving.
  it('still waits on the page after the next one', async () => {
    const { api, items, store, newStore } = await shopWithOneCopy();
    api.leavePage = true;
    void store.setQuantity(1, 4);
    await settle();
    void newStore().load();
    await settle();

    const loading = newStore().load();
    await settle();
    items.set(1, 4);
    await vi.advanceTimersByTimeAsync(1_000);

    expect(quantities(await loading)).toEqual([[1, 4]]);
  });

  // Edge case: the page could not read the cart before the add, so nobody knows how many
  // copies to wait for. The old cart must not be taken for the new one.
  it('shows the saved add when the page did not know the cart before it', async () => {
    const { api, items, newStore } = await shopWithOneCopy();
    const page = newStore();
    api.failure = new TypeError('Failed to fetch');
    await expect(page.load()).rejects.toThrow('Failed to fetch');
    api.leavePage = true;
    void page.add(1);
    await settle();

    const loading = newStore().load();
    await settle();
    items.set(1, 2);
    await vi.advanceTimersByTimeAsync(SENT_CHANGE_LIMIT_MS + 1_000);

    expect(quantities(await loading)).toEqual([[1, 2]]);
  });

  // Edge case: some browsers fail the request, and the read after it, while the page closes.
  it('waits too when the page saw both the change and the cart fail', async () => {
    const { api, items, store, newStore } = await shopWithOneCopy();
    api.failure = new TypeError('Failed to fetch');
    api.onRequest = () => {
      api.onRequest = () => {
        api.failure = new TypeError('Failed to fetch');
      };
    };
    await expect(store.setQuantity(1, 4)).rejects.toBeInstanceOf(UnconfirmedChangeError);

    const loading = newStore().load();
    await settle();
    items.set(1, 4);
    await vi.advanceTimersByTimeAsync(1_000);

    expect(quantities(await loading)).toEqual([[1, 4]]);
  });

  it('stops waiting for a change that never arrives and shows the cart of the shop', async () => {
    const { api, store, newStore } = await shopWithOneCopy();
    api.leavePage = true;
    void store.setQuantity(1, 4);
    await settle();

    let shown: ReturnType<typeof quantities> | undefined;
    void newStore()
      .load()
      .then((cart) => {
        shown = quantities(cart);
      });
    // The 5 seconds are written out, not taken from the constant, so that another limit
    // fails here. A shorter one shows the old cart while the shop is still saving; a longer
    // one leaves the page without a cart. The last read can come a moment after the limit.
    await vi.advanceTimersByTimeAsync(4_500);
    expect(shown).toBeUndefined();
    await vi.advanceTimersByTimeAsync(1_000);

    expect(shown).toEqual([[1, 1]]);
  });

  // Edge case: another tab changes the cart right after the wait. The change that was waited
  // for is not in the cart any more, and waiting for it again would be wrong.
  it('does not wait again for a change that has been seen in the cart', async () => {
    const { api, items, store, newStore } = await shopWithOneCopy();
    api.leavePage = true;
    void store.setQuantity(1, 4);
    await settle();
    items.set(1, 4);
    await newStore().load();
    items.set(1, 7);
    api.calls.length = 0;

    expect(quantities(await newStore().load())).toEqual([[1, 7]]);
    expect(api.calls).toEqual(['get']);
  });

  // The clock can also be set back, and the wait must not last until it catches up.
  it.each([
    ['long ago', SENT_CHANGE_LIMIT_MS],
    ['in the future', -60_000],
  ])('does not wait for a change that was sent %s', async (_, passed) => {
    const { api, store, newStore } = await shopWithOneCopy();
    api.leavePage = true;
    void store.setQuantity(1, 4);
    await settle();
    vi.setSystemTime(Date.now() + passed);
    api.calls.length = 0;

    expect(quantities(await newStore().load())).toEqual([[1, 1]]);
    expect(api.calls).toEqual(['get']);
  });

  it.each<{
    name: string;
    change: (store: CartStore) => Promise<unknown>;
    save: (codes: Map<string, string>, id: string) => void;
    expected: string | null;
  }>([
    {
      name: 'a code, typed in small letters and with spaces,',
      change: (store) => store.applyDiscountCode(' vinyl15 '),
      save: (codes, id) => codes.set(id, 'VINYL15'),
      expected: 'VINYL15',
    },
    {
      name: 'the removal of the code',
      change: (store) => store.removeDiscountCode(),
      save: (codes, id) => codes.delete(id),
      expected: null,
    },
  ])('shows the cart with $name that is saved late', async ({ change, save, expected }) => {
    const { api, store, newStore } = await shopWithOneCopy();
    const { id } = (await store.applyDiscountCode('VINYL10')) ?? { id: '' };
    api.leavePage = true;
    void change(store);
    await settle();

    const nextPage = newStore();
    const shown: (string | null | undefined)[] = [];
    nextPage.subscribe((cart) => shown.push(cart?.discountCode));
    void nextPage.load();
    await settle();
    expect(api.calls.at(-1)).toBe('get');
    save(api.codes, id);
    await vi.advanceTimersByTimeAsync(1_000);

    expect(shown).toEqual([expected]);
  });

  // Edge case: the page is gone before the refusal arrives. Nothing tells the next page that
  // the code was refused, so it waits until the limit. The space inside the code must not
  // break the note, or the page would not wait at all, also for a code that is saved.
  it('shows the cart as it is, after the limit, when the code was refused', async () => {
    const { api, store, newStore } = await shopWithOneCopy();
    api.leavePage = true;
    void store.applyDiscountCode('NO SUCH CODE');
    await settle();

    let shown: ReturnType<typeof quantities> | undefined;
    void newStore()
      .load()
      .then((cart) => {
        shown = quantities(cart);
      });
    await vi.advanceTimersByTimeAsync(4_500);
    expect(shown).toBeUndefined();
    await vi.advanceTimersByTimeAsync(1_000);

    expect(shown).toEqual([[1, 1]]);
  });

  it('ignores a damaged note', async () => {
    const { api, stored, store, newStore } = await shopWithOneCopy();
    api.leavePage = true;
    void store.setQuantity(1, 4);
    await settle();
    for (const key of stored.keys()) if (key !== CART_ID_KEY) stored.set(key, 'damaged');
    api.calls.length = 0;

    expect(quantities(await newStore().load())).toEqual([[1, 1]]);
    expect(api.calls).toEqual(['get']);
  });

  // The clock stands still in these three: a page that waited would never load.
  it('reads the cart once after a change that was answered', async () => {
    const { api, items, store, newStore } = await shopWithOneCopy();
    await store.setQuantity(1, 4);
    // Another tab has changed it since: waiting for 4 copies would be wrong.
    items.set(1, 7);
    api.calls.length = 0;

    expect(quantities(await newStore().load())).toEqual([[1, 7]]);
    expect(api.calls).toEqual(['get']);
  });

  it('reads the cart once after a change that was refused', async () => {
    const { api, store, newStore } = await shopWithOneCopy();
    api.failure = new ApiError(500, 'Internal Server Error', 'Something went wrong.');
    await expect(store.setQuantity(1, 4)).rejects.toMatchObject({ status: 500 });
    api.calls.length = 0;

    expect(quantities(await newStore().load())).toEqual([[1, 1]]);
    expect(api.calls).toEqual(['get']);
  });

  it('does not wait for a change refused for lack of stock, even while that page reads the cart', async () => {
    const { api, items, store, newStore } = await shopWithOneCopy();
    api.stock.set(1, 3);
    // The shopper leaves after the refusal and before the page has read the cart again.
    api.onRequest = () => {
      api.onRequest = () => {
        api.calls.length = 0;
        void newStore()
          .load()
          .then((cart) => {
            shown = quantities(cart);
          });
      };
    };
    let shown: ReturnType<typeof quantities> | undefined;

    await expect(store.setQuantity(1, 4)).rejects.toMatchObject({ status: 409 });
    await settle();

    expect(shown).toEqual([[1, 1]]);
    expect(api.calls).toEqual(['get']);
    expect(items.get(1)).toBe(1);
  });

  // Edge case: the page is gone before the refusal arrives, so nobody removes its note. The
  // stock tells the next page that the change can never be in the cart.
  it.each<{ name: string; change: (store: CartStore) => Promise<unknown> }>([
    { name: 'a quantity', change: (store) => store.setQuantity(1, 2) },
    { name: 'an add', change: (store) => store.add(1) },
  ])('soon stops waiting for $name above the stock', async ({ change }) => {
    const { api, store, newStore } = await shopWithOneCopy();
    api.stock.set(1, 1);
    api.leavePage = true;
    void change(store);
    await settle();

    let shown: ReturnType<typeof quantities> | undefined;
    void newStore()
      .load()
      .then((cart) => {
        shown = quantities(cart);
      });
    await vi.advanceTimersByTimeAsync(500);

    expect(shown).toEqual([[1, 1]]);
  });

  // Edge cases: the shop accepts these quantities. The first is exactly the stock. The
  // second is above it, but it lowers a cart that already held more.
  it.each([
    { name: 'raised to exactly the stock', stock: 4, before: 1 },
    { name: 'lowered to one above the stock', stock: 3, before: 5 },
  ])('still waits for a quantity $name', async ({ stock, before }) => {
    const { api, items, store, newStore } = await shopWithOneCopy();
    items.set(1, before);
    api.stock.set(1, stock);
    api.leavePage = true;
    void store.setQuantity(1, 4);
    await settle();

    const loading = newStore().load();
    await vi.advanceTimersByTimeAsync(1_000);
    items.set(1, 4);
    await vi.advanceTimersByTimeAsync(1_000);

    expect(quantities(await loading)).toEqual([[1, 4]]);
  });

  // Edge case: not knowing the stock is no reason to show an old cart, or none.
  it('still waits when the stock cannot be read', async () => {
    const { api, items, store, newStore } = await shopWithOneCopy();
    api.leavePage = true;
    void store.setQuantity(1, 4);
    await settle();

    const loading = newStore().load();
    await settle();
    api.onRequest = () => {
      api.onRequest = () => {
        api.failure = new TypeError('Failed to fetch');
      };
    };
    await vi.advanceTimersByTimeAsync(1_000);
    expect(api.calls).toContain('record');
    items.set(1, 4);
    await vi.advanceTimersByTimeAsync(1_000);

    expect(quantities(await loading)).toEqual([[1, 4]]);
  });

  it('reads the cart once after a lost change that the page already reported', async () => {
    const { api, store, newStore } = await shopWithOneCopy();
    api.failure = new TypeError('Failed to fetch');
    await expect(store.setQuantity(1, 4)).rejects.toBeInstanceOf(UnconfirmedChangeError);
    api.calls.length = 0;

    expect(quantities(await newStore().load())).toEqual([[1, 1]]);
    expect(api.calls).toEqual(['get']);
  });
});

// The shop has 3 copies, and another tab has already put all of them in the cart. The page
// still counts 1, so without reading the cart again it would go on showing that.
describe('cart store: a change refused for lack of stock', () => {
  async function shopWithAnotherTab() {
    const shop = setup();
    const { id } = await shop.store.add(1);
    shop.api.stock.set(1, 3);
    const otherTab = shop.newStore();
    await otherTab.load();
    await otherTab.setQuantity(1, 3);
    const shown: (Cart | null)[] = [];
    shop.store.subscribe((cart) => shown.push(cart));
    return { ...shop, id, shown };
  }

  it.each<{ name: string; change: (store: CartStore) => Promise<unknown> }>([
    { name: 'an add', change: (store) => store.add(1) },
    { name: 'a quantity', change: (store) => store.setQuantity(1, 4) },
  ])('reports why and publishes the cart of the server after $name', async ({ change }) => {
    const { store, shown } = await shopWithAnotherTab();

    await expect(change(store)).rejects.toMatchObject({
      status: 409,
      detail: 'Only 3 copies of "Kind of Blue" are in stock.',
    });

    expect(shown.map(quantities)).toEqual([[[1, 3]]]);
    expect(quantities(store.lastConfirmed())).toEqual([[1, 3]]);
  });

  // Edge case: the reason is known, so failing to read the cart must not replace it.
  it('still reports why when the cart cannot be read', async () => {
    const { api, store, shown } = await shopWithAnotherTab();
    api.onRequest = () => {
      api.onRequest = () => {
        api.failure = new TypeError('Failed to fetch');
      };
    };

    await expect(store.setQuantity(1, 4)).rejects.toMatchObject({ status: 409 });

    expect(shown).toEqual([]);
    expect(quantities(store.lastConfirmed())).toEqual([[1, 1]]);
  });
});

describe('cart store: the discount code', () => {
  /** A cart with one record and the code VINYL10. */
  async function shopWithCode() {
    const shop = setup();
    const { id } = await shop.store.add(1);
    await shop.store.applyDiscountCode('VINYL10');
    shop.api.calls.length = 0;
    return { ...shop, id };
  }

  it('is applied, replaced and removed, and the next page has it', async () => {
    const { store, newStore } = await shopWithCode();
    expect((await newStore().load())?.discountCode).toBe('VINYL10');

    expect((await store.applyDiscountCode('VINYL15'))?.discountCode).toBe('VINYL15');
    expect((await newStore().load())?.discountCode).toBe('VINYL15');

    expect((await store.removeDiscountCode())?.discountCode).toBeNull();
    expect((await newStore().load())?.discountCode).toBeNull();
  });

  // Edge case: in the meantime, another tab has replaced the code. The page must show the
  // reason and the cart as it is now.
  it.each([
    { name: 'does not exist', code: 'NOPE', status: 404 },
    { name: 'has expired', code: 'SUMMER10', status: 409 },
  ])('reports a code that $name and publishes the cart of the server', async ({ code, status }) => {
    const { api, id, store, stored } = await shopWithCode();
    api.codes.set(id, 'VINYL15');

    await expect(store.applyDiscountCode(code)).rejects.toMatchObject({ status });

    expect(store.lastConfirmed()?.discountCode).toBe('VINYL15');
    expect(stored.get(CART_ID_KEY)).toBe(id);
  });

  // Edge case: the reason is known, so failing to read the cart must not replace it.
  it('still reports the unknown code when the cart cannot be read', async () => {
    const { api, store } = await shopWithCode();
    api.onRequest = () => {
      api.onRequest = () => {
        api.failure = new TypeError('Failed to fetch');
      };
    };

    await expect(store.applyDiscountCode('NOPE')).rejects.toMatchObject({ status: 404 });

    expect(store.lastConfirmed()?.discountCode).toBe('VINYL10');
  });

  // Edge case: the same 404 as for an unknown code, but here the cart is gone.
  it('ends with no cart when the cart no longer exists', async () => {
    const applying = setup(UNKNOWN_CART_ID);
    expect(await applying.store.applyDiscountCode('VINYL10')).toBeNull();
    expect(applying.stored.has(CART_ID_KEY)).toBe(false);

    const removing = setup(UNKNOWN_CART_ID);
    expect(await removing.store.removeDiscountCode()).toBeNull();
    expect(removing.stored.has(CART_ID_KEY)).toBe(false);
  });

  // Edge case: two tabs, or a double click on the button that removes it.
  it('answers with the cart when the code to remove is already gone', async () => {
    const { api, id, store } = await shopWithCode();
    api.codes.delete(id);

    const cart = await store.removeDiscountCode();

    expect(quantities(cart)).toEqual([[1, 1]]);
    expect(cart?.discountCode).toBeNull();
  });

  it('is a success when the answer is lost but the cart has the change', async () => {
    const { api, store } = await shopWithCode();

    api.loseAnswer = true;
    expect((await store.applyDiscountCode(' vinyl15 '))?.discountCode).toBe('VINYL15');
    api.loseAnswer = true;
    expect((await store.removeDiscountCode())?.discountCode).toBeNull();
  });

  it('is uncertain when the answer is lost and the cart does not have the change', async () => {
    const { api, store } = await shopWithCode();

    api.failure = new TypeError('Failed to fetch');
    const applying: unknown = await store.applyDiscountCode('VINYL15').catch((e: unknown) => e);
    api.failure = new TypeError('Failed to fetch');
    const removing: unknown = await store.removeDiscountCode().catch((e: unknown) => e);

    for (const error of [applying, removing]) {
      expect(error).toBeInstanceOf(UnconfirmedChangeError);
      expect(error).toMatchObject({ cart: { discountCode: 'VINYL10' } });
    }
  });

  it('waits for the changes before it, and the browser asks before leaving', async () => {
    const { api, store, unsent } = await shopWithCode();
    unsent.length = 0;
    let unsentWhileChanging: boolean[] = [];
    api.onRequest = () => {
      unsentWhileChanging = [...unsent];
    };

    const [, cart] = await Promise.all([
      store.setQuantity(1, 3),
      store.applyDiscountCode('VINYL15'),
    ]);

    expect(api.calls).toEqual(['change', 'apply code']);
    expect(quantities(cart)).toEqual([[1, 3]]);
    expect(unsentWhileChanging.at(-1)).toBe(true);
    expect(unsent.at(-1)).toBe(false);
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
