/**
 * Cart endpoints (`/api/carts`). Types mirror the API's JSON exactly
 * (docs/api-conventions.md, section 8). Every function resolves to the whole
 * cart, total included, so no amount is ever computed here (section 4).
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
  /** Decimal string with exactly two decimals; `"0.00"` for an empty cart. */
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

function cartPath(cartId: string): string {
  return `/carts/${encodeURIComponent(cartId)}`;
}

function itemPath(cartId: string, recordId: number): string {
  return `${cartPath(cartId)}/items/${String(recordId)}`;
}
