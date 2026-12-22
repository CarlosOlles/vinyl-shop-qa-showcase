/**
 * The browser's cart. The cart itself lives on the server; the browser keeps
 * only its id, in localStorage, so the cart survives a reload and moving between
 * pages (every page of this multi-page app creates its own store, ADR 0005).
 *
 * - The cart is created on the first add, so looking around creates none.
 * - An id the API does not know is forgotten; the next add starts a new cart.
 * - Actions run one after the other: two quick first adds create one cart, and
 *   the last quantity asked for is the one that stays.
 */
import {
  addCartItem,
  changeCartItemQuantity,
  createCart,
  getCart,
  removeCartItem,
  type Cart,
  type NewCartItem,
} from '../api/cart';
import { ApiError } from '../api/client';

/** localStorage key holding the cart id. */
export const CART_ID_KEY = 'vinyl-shop.cartId';

const UUID = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;

/** The API functions the store needs; tests pass a fake. */
export interface CartApi {
  createCart: () => Promise<Cart>;
  getCart: (cartId: string) => Promise<Cart>;
  addCartItem: (cartId: string, item: NewCartItem) => Promise<Cart>;
  changeCartItemQuantity: (cartId: string, recordId: number, quantity: number) => Promise<Cart>;
  removeCartItem: (cartId: string, recordId: number) => Promise<Cart>;
}

export type CartListener = (cart: Cart | null) => void;

/**
 * Every action resolves to the cart after it (`null`: there is no cart) and
 * rejects, keeping the stored id, when the API or the network fails.
 */
export interface CartStore {
  /** Reads the cart. */
  load: () => Promise<Cart | null>;
  /** Adds one copy of a record, creating the cart if there is none. */
  add: (recordId: number) => Promise<Cart>;
  /** Sets a quantity (an integer from 1). The cart may no longer hold the record. */
  setQuantity: (recordId: number, quantity: number) => Promise<Cart | null>;
  /** Takes a record out; one that is already gone is a success. */
  remove: (recordId: number) => Promise<Cart | null>;
  /** The cart after the last action that succeeded: what to show when one fails. */
  lastConfirmed: () => Cart | null;
  /** Calls `listener` after every successful load or change. */
  subscribe: (listener: CartListener) => void;
}

/**
 * @param getStorage a function, because merely reading `localStorage` throws when
 *     the browser blocks it: that must fail the cart action, not the whole page
 */
export function createCartStore(
  api: CartApi,
  getStorage: () => Pick<Storage, 'getItem' | 'setItem' | 'removeItem'>,
): CartStore {
  const listeners: CartListener[] = [];
  let lastAction: Promise<unknown> = Promise.resolve();
  let pendingLoad: Promise<Cart | null> | null = null;
  let confirmedCart: Cart | null = null;

  /** Runs an action when the ones before it have finished, well or badly. */
  function enqueue<T extends Cart | null>(action: () => Promise<T>): Promise<T> {
    const run = async (): Promise<T> => {
      const cart = await action();
      confirmedCart = cart;
      for (const listener of listeners) listener(cart);
      return cart;
    };
    const result = lastAction.then(run, run);
    lastAction = result;
    pendingLoad = null;
    return result;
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

  async function addToNewCart(item: NewCartItem): Promise<Cart> {
    const { id } = await api.createCart();
    getStorage().setItem(CART_ID_KEY, id);
    return api.addCartItem(id, item);
  }

  async function addItem(item: NewCartItem): Promise<Cart> {
    const id = storedId();
    if (id === null) return addToNewCart(item);
    try {
      return await api.addCartItem(id, item);
    } catch (error: unknown) {
      // The 404 is about the cart or about the record; only reading the cart tells.
      if (isNotFound(error) && (await readCart()) === null) return addToNewCart(item);
      throw error;
    }
  }

  async function changeItem(change: (cartId: string) => Promise<Cart>): Promise<Cart | null> {
    const id = storedId();
    if (id === null) return null;
    try {
      return await change(id);
    } catch (error: unknown) {
      // The cart or only the item is gone; either way the cart as it is now is the answer.
      if (isNotFound(error)) return readCart();
      throw error;
    }
  }

  return {
    load() {
      // The header and the cart page both load on start; one request answers both.
      if (pendingLoad !== null) return pendingLoad;
      const load = enqueue(readCart);
      const clear = (): void => {
        if (pendingLoad === load) pendingLoad = null;
      };
      load.then(clear, clear);
      pendingLoad = load;
      return load;
    },
    add: (recordId) => enqueue(() => addItem({ recordId, quantity: 1 })),
    setQuantity: (recordId, quantity) =>
      enqueue(() => changeItem((id) => api.changeCartItemQuantity(id, recordId, quantity))),
    remove: (recordId) => enqueue(() => changeItem((id) => api.removeCartItem(id, recordId))),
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

function isNotFound(error: unknown): boolean {
  return error instanceof ApiError && error.status === 404;
}

/** The page's cart, shared by the header and the page's own controls. */
export const cartStore = createCartStore(
  { createCart, getCart, addCartItem, changeCartItemQuantity, removeCartItem },
  () => localStorage,
);
