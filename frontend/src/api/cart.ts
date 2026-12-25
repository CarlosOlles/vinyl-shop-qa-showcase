/**
 * Cart endpoints (`/api/carts`). Types mirror the API's JSON exactly
 * (docs/api-conventions.md, section 8). Every function resolves to the whole
 * cart, amounts included, so no amount is ever computed here (section 4).
 *
 * Which cart the browser owns is not decided here but in `state/cart-store.ts`.
 */
import { getJson, sendJson } from './client';

/** One record in the cart; `recordId` identifies it, there is no item id. */
export interface CartItem {
  recordId: number;
  artist: string;
  title: string;
  /** Current price of one copy, a decimal string with exactly two decimals. */
  price: string;
  quantity: number;
  /** Price times quantity, a decimal string with exactly two decimals. */
  lineTotal: string;
}

export interface Cart {
  /** Random UUID, the only key to the cart. */
  id: string;
  /** One item per record, in the order the records were first added. */
  items: CartItem[];
  /** Sum of the line totals. Like the two other amounts, a decimal string with two decimals. */
  subtotal: string;
  /** The code of the cart, in capital letters, also when it has expired; `null` without one. */
  discountCode: string | null;
  /** Whether that code has expired, so it takes nothing off. */
  discountCodeExpired: boolean;
  /** What the code takes off; never negative. */
  discount: string;
  /** What the shopper pays: the subtotal minus the discount. */
  total: string;
}

export interface NewCartItem {
  recordId: number;
  /** Copies to add to the ones already in the cart; an integer from 1. */
  quantity: number;
}

/** `POST /api/carts`: a new, empty cart. */
export function createCart(fetchFn: typeof fetch = fetch): Promise<Cart> {
  return sendJson<Cart>('POST', '/carts', undefined, fetchFn);
}

/** `GET /api/carts/{id}`. Rejects with a 404 `ApiError` when the cart does not exist. */
export function getCart(cartId: string, fetchFn: typeof fetch = fetch): Promise<Cart> {
  return getJson<Cart>(cartPath(cartId), fetchFn);
}

/**
 * `POST /api/carts/{id}/items`: adds copies of a record. Not idempotent:
 * repeating it adds again. A 404 means the cart or the record does not exist.
 */
export function addCartItem(
  cartId: string,
  item: NewCartItem,
  fetchFn: typeof fetch = fetch,
): Promise<Cart> {
  return sendJson<Cart>('POST', `${cartPath(cartId)}/items`, item, fetchFn);
}

/**
 * `PUT /api/carts/{id}/items/{recordId}`: sets the quantity (an integer from 1).
 * A 404 means the cart does not exist or does not hold the record.
 */
export function changeCartItemQuantity(
  cartId: string,
  recordId: number,
  quantity: number,
  fetchFn: typeof fetch = fetch,
): Promise<Cart> {
  return sendJson<Cart>('PUT', itemPath(cartId, recordId), { quantity }, fetchFn);
}

/**
 * `DELETE /api/carts/{id}/items/{recordId}`: takes the record out. A 404 means
 * the cart does not exist or no longer holds the record.
 */
export function removeCartItem(
  cartId: string,
  recordId: number,
  fetchFn: typeof fetch = fetch,
): Promise<Cart> {
  return sendJson<Cart>('DELETE', itemPath(cartId, recordId), undefined, fetchFn);
}

/**
 * `POST /api/carts/{id}/discount-code`: puts a code in the cart, in place of the one it
 * has. The API ignores capital letters and surrounding spaces. A 404 means the cart or the
 * code does not exist, a 409 that the code has expired, and a 400 that it is empty.
 */
export function applyDiscountCode(
  cartId: string,
  code: string,
  fetchFn: typeof fetch = fetch,
): Promise<Cart> {
  return sendJson<Cart>('POST', discountCodePath(cartId), { code }, fetchFn);
}

/**
 * `DELETE /api/carts/{id}/discount-code`. A 404 means the cart does not exist or no longer
 * has a code.
 */
export function removeDiscountCode(cartId: string, fetchFn: typeof fetch = fetch): Promise<Cart> {
  return sendJson<Cart>('DELETE', discountCodePath(cartId), undefined, fetchFn);
}

function cartPath(cartId: string): string {
  return `/carts/${encodeURIComponent(cartId)}`;
}

function itemPath(cartId: string, recordId: number): string {
  return `${cartPath(cartId)}/items/${String(recordId)}`;
}

function discountCodePath(cartId: string): string {
  return `${cartPath(cartId)}/discount-code`;
}
