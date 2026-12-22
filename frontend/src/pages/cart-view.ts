/**
 * The cart page's logic, kept free of the DOM so it can be unit tested in Node
 * (vitest.config.ts): what to show for a cart, which quantities to accept and
 * what to announce after a change. `cart.ts` only turns this into elements.
 */
import type { Cart, CartItem } from '../api/cart';
import { formatPrice } from '../shared/price';

/** The API stores a quantity as a 32-bit int; one more would be a 400. */
const MAX_QUANTITY = 2 ** 31 - 1;

export interface CartLineView {
  recordId: number;
  href: string;
  title: string;
  artist: string;
  price: string;
  quantity: number;
  lineTotal: string;
}

export type CartView =
  { kind: 'empty'; message: string } | { kind: 'list'; lines: CartLineView[]; total: string };

/** What to show for the cart; amounts are the API's, never computed here. */
export function cartView(cart: Cart | null): CartView {
  if (cart === null || cart.items.length === 0) {
    return { kind: 'empty', message: 'Your cart is empty.' };
  }
  return { kind: 'list', lines: cart.items.map(toLine), total: formatPrice(cart.total) };
}

/** The quantity typed in a field, or `null` when the API would refuse it. */
export function parseQuantity(raw: string): number | null {
  const quantity = Number(raw);
  return Number.isInteger(quantity) && quantity >= 1 && quantity <= MAX_QUANTITY ? quantity : null;
}

/** What to announce after a quantity was changed: the state the cart really has now. */
export function quantityMessage(cart: Cart | null, recordId: number, title: string): string {
  const item = cart?.items.find((candidate) => candidate.recordId === recordId);
  if (cart === null || item === undefined) {
    return `${title} is no longer in your cart.`;
  }
  return `${title}: quantity ${String(item.quantity)}. Cart total: ${formatPrice(cart.total)}.`;
}

function toLine(item: CartItem): CartLineView {
  return {
    recordId: item.recordId,
    href: `/record.html?id=${String(item.recordId)}`,
    title: item.title,
    artist: item.artist,
    price: formatPrice(item.price),
    quantity: item.quantity,
    lineTotal: formatPrice(item.lineTotal),
  };
}
