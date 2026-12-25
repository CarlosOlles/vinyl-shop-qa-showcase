/**
 * The browser's cart. The cart itself lives on the server; the browser keeps
 * only its id, in localStorage, so the cart survives a reload and moving between
 * pages (every page of this multi-page app creates its own store, ADR 0005).
 *
 * - The cart is created on the first add, so looking around creates none.
 * - An id the API does not know is forgotten; the next add starts a new cart.
 * - Actions run one after the other: two quick first adds create one cart, and
 *   the last quantity asked for is the one that stays.
 * - A change without an answer may have been saved. It is never sent again, because
 *   a second add would be a second copy; the cart is read to see what happened.
 * - A change that waits for its turn would be lost with the page, so the browser
 *   asks before leaving while there is one.
 * - A change that was sent may still be on its way when the next page reads the cart. A
 *   note in localStorage, kept until the answer, tells that page what to wait for. It
 *   does not wait for more copies than the stock, because the shop refuses that change.
 * - A discount code is a change like the others: the browser delivers it although the page
 *   is gone, and the next page waits until the cart has it. If the shop refused the code,
 *   the next page cannot know it. It waits until the limit and shows the cart without the
 *   code. That is better than showing a total that is about to change. The page never sends
 *   the code again to find out: another tab may have replaced it since.
 * - A change is refused when the shop has too few copies. The cart may have changed in
 *   another tab, so it is read again and every part of the page shows the real one.
 */
import {
  addCartItem,
  applyDiscountCode,
  changeCartItemQuantity,
  createCart,
  getCart,
  removeCartItem,
  removeDiscountCode,
  type Cart,
  type NewCartItem,
} from '../api/cart';
import { ApiError } from '../api/client';
import { getRecord } from '../api/records';

/** localStorage key holding the cart id. */
export const CART_ID_KEY = 'vinyl-shop.cartId';

/**
 * localStorage key of the note about a change that has no answer yet. It has three parts
 * with spaces between them: the record, its quantity after the change and the time it was
 * sent. For a discount code, the first two are `CODE_NOTE` and the code after the change.
 */
const SENT_CHANGE_KEY = 'vinyl-shop.sentChange';

/** In the note, takes the place of the record when the change is about the discount code. */
const CODE_NOTE = 'code';

/** How long after a change was sent a page still waits to see it in the cart. */
export const SENT_CHANGE_LIMIT_MS = 5_000;

/** Time between two reads of the cart while waiting. */
const SENT_CHANGE_RETRY_MS = 250;

const UUID = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;

/** The API functions the store needs; tests pass a fake. */
export interface CartApi {
  createCart: () => Promise<Cart>;
  getCart: (cartId: string) => Promise<Cart>;
  addCartItem: (cartId: string, item: NewCartItem) => Promise<Cart>;
  changeCartItemQuantity: (cartId: string, recordId: number, quantity: number) => Promise<Cart>;
  removeCartItem: (cartId: string, recordId: number) => Promise<Cart>;
  applyDiscountCode: (cartId: string, code: string) => Promise<Cart>;
  removeDiscountCode: (cartId: string) => Promise<Cart>;
  getRecord: (recordId: number) => Promise<{ stock: number }>;
}

/**
 * A change was sent but no answer came, and the cart does not prove that it was
 * saved. `fetch` fails in the same way when the request never arrived and when only the
 * answer was lost, so nobody may tell the shopper that nothing changed.
 */
export class UnconfirmedChangeError extends Error {
  /** The cart read after the failure (`null`: there is none); `undefined` if that failed too. */
  readonly cart: Cart | null | undefined;

  constructor(cause: unknown, cart: Cart | null | undefined) {
    super(`No answer to a cart change: ${String(cause)}`, { cause });
    this.name = 'UnconfirmedChangeError';
    this.cart = cart;
  }
}

export type CartListener = (cart: Cart | null) => void;

/**
 * Every action resolves to the cart after it (`null`: there is no cart) and
 * rejects, keeping the stored id, when the API or the network fails. A change that
 * was sent and got no answer rejects with `UnconfirmedChangeError`, unless the cart
 * shows that it was saved.
 */
export interface CartStore {
  /**
   * Reads the cart. If the page before this one left a change on its way, waits until the
   * cart has it, but not longer than `SENT_CHANGE_LIMIT_MS` after it was sent, nor once it
   * is known that the stock is too low for it.
   */
  load: () => Promise<Cart | null>;
  /** Adds one copy of a record, creating the cart if there is none. */
  add: (recordId: number) => Promise<Cart>;
  /** Sets a quantity (an integer from 1). The cart may no longer hold the record. */
  setQuantity: (recordId: number, quantity: number) => Promise<Cart | null>;
  /** Takes a record out; one that is already gone is a success. */
  remove: (recordId: number) => Promise<Cart | null>;
  /** Puts a discount code in the cart, as typed. Rejects when the shop refuses the code. */
  applyDiscountCode: (code: string) => Promise<Cart | null>;
  /** Takes the discount code out; one that is already gone is a success. */
  removeDiscountCode: () => Promise<Cart | null>;
  /**
   * The last cart the server sent: what to show when an action fails. After a change
   * refused for lack of stock, or a refused discount code, it is the cart as it is now,
   * unless it could not be read.
   */
  lastConfirmed: () => Cart | null;
  /** Calls `listener` with every cart the server sends. */
  subscribe: (listener: CartListener) => void;
}

/** Identifies one change while it waits to be sent. */
type Change = object;

/**
 * @param getStorage a function, because merely reading `localStorage` throws when
 *     the browser blocks it: that must fail the cart action, not the whole page
 * @param onUnsentChange told `true` when some change starts to wait to be sent and
 *     `false` when none is left waiting
 */
export function createCartStore(
  api: CartApi,
  getStorage: () => Pick<Storage, 'getItem' | 'setItem' | 'removeItem'>,
  onUnsentChange: (hasUnsent: boolean) => void = () => undefined,
): CartStore {
  const listeners: CartListener[] = [];
  let lastAction: Promise<unknown> = Promise.resolve();
  let pendingLoad: Promise<Cart | null> | null = null;
  let confirmedCart: Cart | null = null;
  const unsentChanges = new Set<Change>();

  function publish(cart: Cart | null): void {
    confirmedCart = cart;
    for (const listener of listeners) listener(cart);
  }

  /** Runs an action when the ones before it have finished, well or badly. */
  function enqueue<T extends Cart | null>(action: () => Promise<T>): Promise<T> {
    const run = async (): Promise<T> => {
      try {
        const cart = await action();
        publish(cart);
        return cart;
      } catch (error: unknown) {
        if (error instanceof UnconfirmedChangeError && error.cart !== undefined) {
          publish(error.cart);
        }
        throw error;
      }
    };
    const result = lastAction.then(run, run);
    lastAction = result;
    pendingLoad = null;
    return result;
  }

  /** Queues a change, which counts as unsent until `send` or its end. */
  function enqueueChange<T extends Cart | null>(action: (change: Change) => Promise<T>) {
    const change: Change = {};
    markUnsent(change);
    return enqueue(async () => {
      try {
        return await action(change);
      } finally {
        markSent(change);
      }
    });
  }

  function markUnsent(change: Change): void {
    unsentChanges.add(change);
    if (unsentChanges.size === 1) onUnsentChange(true);
  }

  function markSent(change: Change): void {
    if (unsentChanges.delete(change) && unsentChanges.size === 0) onUnsentChange(false);
  }

  /**
   * Sends the change itself; without an answer, reads the cart to see what is known.
   *
   * @param note the first two parts of the note for the next page (`SENT_CHANGE_KEY`)
   */
  async function send(change: Change, note: string, request: () => Promise<Cart>): Promise<Cart> {
    getStorage().setItem(SENT_CHANGE_KEY, `${note} ${String(Date.now())}`);
    markSent(change);
    try {
      const cart = await request();
      forgetSentChange();
      return cart;
    } catch (error: unknown) {
      if (error instanceof ApiError) {
        forgetSentChange();
        if (error.status === 409) await publishCurrentCart();
        throw error;
      }
      const cart = await readCart().catch(() => undefined);
      // With no cart either, the page may be closing: the next one still has to wait.
      if (cart !== undefined) forgetSentChange();
      throw new UnconfirmedChangeError(error, cart);
    }
  }

  /** If the cart cannot be read, the last one stays: the refusal is what matters. */
  async function publishCurrentCart(): Promise<void> {
    const cart = await readCart().catch(() => undefined);
    if (cart !== undefined) publish(cart);
  }

  function forgetSentChange(): void {
    getStorage().removeItem(SENT_CHANGE_KEY);
  }

  /** Reads the cart until it has the change of the note, if there is one. */
  async function readCartWithSentChange(): Promise<Cart | null> {
    const note = getStorage().getItem(SENT_CHANGE_KEY);
    let cart = await readCart();
    if (note === null) return cart;
    // In a damaged note the time is missing or not a number, which is never recent.
    const [subject, value, sentAt] = note.split(' ');
    while (cart !== null && !hasChange(cart, note) && isRecent(Number(sentAt))) {
      await new Promise((resolve) => setTimeout(resolve, SENT_CHANGE_RETRY_MS));
      cart = await readCart();
      if (subject === CODE_NOTE) continue;
      // Only a change that raises the quantity can be refused for lack of stock.
      const [recordId, quantity] = [Number(subject), Number(value)];
      if (itemQuantity(cart, recordId) < quantity && (await isAboveStock(recordId, quantity))) {
        break;
      }
    }
    forgetSentChange();
    return cart;
  }

  /** `false` too when the stock cannot be read: then the change may still be saved. */
  async function isAboveStock(recordId: number, quantity: number): Promise<boolean> {
    try {
      return quantity > (await api.getRecord(recordId)).stock;
    } catch {
      return false;
    }
  }

  function storedId(): string | null {
    const id = getStorage().getItem(CART_ID_KEY);
    return id !== null && UUID.test(id) ? id : null;
  }

  /** The stored cart, or `null` after forgetting an id the API does not know. */
  async function readCart(): Promise<Cart | null> {
    const id = storedId();
    if (id === null) return null;
    try {
      return await api.getCart(id);
    } catch (error: unknown) {
      if (!isNotFound(error)) throw error;
      // Another tab may have started a new cart in the meantime: keep that one.
      if (storedId() === id) getStorage().removeItem(CART_ID_KEY);
      return null;
    }
  }

  async function addToNewCart(change: Change, item: NewCartItem): Promise<Cart> {
    const { id } = await api.createCart();
    getStorage().setItem(CART_ID_KEY, id);
    return send(change, itemNote(item.recordId, item.quantity), () => api.addCartItem(id, item));
  }

  async function addItem(change: Change, item: NewCartItem): Promise<Cart> {
    const id = storedId();
    if (id === null) return addToNewCart(change, item);
    const { recordId } = item;
    // The cart can be unknown: it could not be read, or another tab has started a new one.
    const copies = confirmedCart?.id === id ? itemQuantity(confirmedCart, recordId) : NaN;
    try {
      return await send(change, itemNote(recordId, copies + item.quantity), () =>
        api.addCartItem(id, item),
      );
    } catch (error: unknown) {
      // The 404 is about the cart or about the record; only reading the cart tells.
      if (!isNotFound(error)) throw error;
      // Refused, so not saved: if the cart is the reason, it has to be sent to a new one.
      markUnsent(change);
      if ((await readCart()) === null) return addToNewCart(change, item);
      throw error;
    }
  }

  /** Sends the change; one without an answer is a success when the cart shows that it was saved. */
  async function sendAndConfirm(
    change: Change,
    note: string,
    request: () => Promise<Cart>,
  ): Promise<Cart | null> {
    try {
      return await send(change, note, request);
    } catch (error: unknown) {
      if (error instanceof UnconfirmedChangeError && error.cart !== undefined) {
        if (hasChange(error.cart, note)) return error.cart;
      }
      throw error;
    }
  }

  /** Changes or removes something that the cart has. */
  async function changeCart(
    change: Change,
    note: string,
    request: (cartId: string) => Promise<Cart>,
  ): Promise<Cart | null> {
    const id = storedId();
    if (id === null) return null;
    try {
      return await sendAndConfirm(change, note, () => request(id));
    } catch (error: unknown) {
      // The cart, or only the item or the code, is gone; either way the cart as it is now is
      // the answer.
      if (isNotFound(error)) return readCart();
      throw error;
    }
  }

  async function applyCode(change: Change, code: string): Promise<Cart | null> {
    const id = storedId();
    if (id === null) return null;
    try {
      return await sendAndConfirm(change, codeNote(code), () => api.applyDiscountCode(id, code));
    } catch (error: unknown) {
      // The 404 is about the cart or about the code; only reading the cart tells.
      if (isNotFound(error)) {
        await publishCurrentCart();
        if (storedId() === null) return null;
      }
      throw error;
    }
  }

  return {
    load() {
      // The header and the cart page both load on start; one request answers both.
      if (pendingLoad !== null) return pendingLoad;
      const load = enqueue(readCartWithSentChange);
      const clear = (): void => {
        if (pendingLoad === load) pendingLoad = null;
      };
      load.then(clear, clear);
      pendingLoad = load;
      return load;
    },
    add: (recordId) => enqueueChange((change) => addItem(change, { recordId, quantity: 1 })),
    setQuantity: (recordId, quantity) =>
      enqueueChange((change) =>
        changeCart(change, itemNote(recordId, quantity), (id) =>
          api.changeCartItemQuantity(id, recordId, quantity),
        ),
      ),
    remove: (recordId) =>
      enqueueChange((change) =>
        changeCart(change, itemNote(recordId, 0), (id) => api.removeCartItem(id, recordId)),
      ),
    applyDiscountCode: (code) => enqueueChange((change) => applyCode(change, code)),
    removeDiscountCode: () =>
      enqueueChange((change) =>
        changeCart(change, codeNote(null), (id) => api.removeDiscountCode(id)),
      ),
    lastConfirmed: () => confirmedCart,
    subscribe: (listener) => {
      listeners.push(listener);
    },
  };
}

/** Copies in the cart, over all records: the number the header shows. */
export function cartItemCount(cart: Cart | null): number {
  return cart?.items.reduce((count, item) => count + item.quantity, 0) ?? 0;
}

/** Copies of one record in the cart; 0 when it is not there. */
export function itemQuantity(cart: Cart | null, recordId: number): number {
  return cart?.items.find((item) => item.recordId === recordId)?.quantity ?? 0;
}

/** The first two parts of the note about a record, which has this quantity after the change. */
function itemNote(recordId: number, quantity: number): string {
  return `${String(recordId)} ${String(quantity)}`;
}

/**
 * The first two parts of the note about the discount code; `null`: the cart has none. The
 * API ignores capital letters and surrounding spaces, so they must not make a difference
 * here. Encoded, because a space inside the code would look like the end of the part.
 */
function codeNote(code: string | null): string {
  return `${CODE_NOTE} ${encodeURIComponent((code ?? '').trim().toUpperCase())}`;
}

/** Whether the cart is as the note says, which may or may not have its third part. */
function hasChange(cart: Cart | null, note: string): boolean {
  const [subject, value] = note.split(' ');
  return subject === CODE_NOTE
    ? codeNote(cart?.discountCode ?? null) === `${subject} ${String(value)}`
    : itemQuantity(cart, Number(subject)) === Number(value);
}

function isNotFound(error: unknown): boolean {
  return error instanceof ApiError && error.status === 404;
}

/** Whether a time is less than `SENT_CHANGE_LIMIT_MS` ago; one in the future is not. */
function isRecent(time: number): boolean {
  const age = Date.now() - time;
  return age >= 0 && age < SENT_CHANGE_LIMIT_MS;
}

/** Makes the browser ask before leaving; it shows its own text, not the page's. */
function askBeforeLeaving(event: BeforeUnloadEvent): void {
  event.preventDefault();
}

/** The page's cart, shared by the header and the page's own controls. */
export const cartStore = createCartStore(
  {
    createCart,
    getCart,
    addCartItem,
    changeCartItemQuantity,
    removeCartItem,
    applyDiscountCode,
    removeDiscountCode,
    getRecord,
  },
  () => localStorage,
  (hasUnsent) => {
    // Only while it is needed: the listener can keep the page out of the browser's
    // back/forward cache (https://web.dev/articles/bfcache).
    if (hasUnsent) addEventListener('beforeunload', askBeforeLeaving);
    else removeEventListener('beforeunload', askBeforeLeaving);
  },
);
