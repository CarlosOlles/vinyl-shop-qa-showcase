/**
 * The "Add to cart" button, used on the catalogue cards and on the record page, with a
 * line under it that says what happened. Each click adds one copy; clicks are queued by
 * the cart store, so the button stays enabled and keeps the focus.
 *
 * The pages leave it out for a sold out record. They can be older than the stock, so the
 * shop decides (docs/api-conventions.md, section 10): when it refuses, the line says why.
 */
import type { Cart } from '../api/cart';
import { errorMessage } from '../api/client';
import { element } from '../shared/dom';
import { UnconfirmedChangeError, cartStore, itemQuantity } from '../state/cart-store';

/** What to announce after adding a record. */
export function addedMessage(cart: Cart, recordId: number): string {
  return `Added. Copies in your cart: ${String(itemQuantity(cart, recordId))}.`;
}

/**
 * What to say when an add failed. Without an answer the shop may have saved it, and a
 * shopper told to try again would get two copies.
 */
function addErrorMessage(error: unknown, recordId: number): string {
  if (error instanceof UnconfirmedChangeError) {
    const uncertain = 'The connection failed, so it is not certain that the record was added.';
    return error.cart === undefined
      ? `${uncertain} Look at your cart before you add it again.`
      : `${uncertain} Copies in your cart now: ${String(itemQuantity(error.cart, recordId))}.`;
  }
  return errorMessage(error, 'The record could not be added. Check your connection and try again.');
}

export function addToCart(recordId: number, title: string): HTMLElement[] {
  const button = element('button', 'Add to cart');
  button.type = 'button';
  // Starts with the visible text, so voice control finds it (WCAG 2.5.3).
  button.setAttribute('aria-label', `Add to cart: ${title}`);
  // In the page before it has text, or screen readers may not announce it.
  const status = element('p');
  status.setAttribute('role', 'status');

  const add = async (): Promise<void> => {
    status.className = '';
    status.textContent = 'Adding…';
    try {
      status.textContent = addedMessage(await cartStore.add(recordId), recordId);
    } catch (error: unknown) {
      status.className = 'error';
      status.textContent = addErrorMessage(error, recordId);
    }
  };
  button.addEventListener('click', () => {
    void add();
  });
  return [button, status];
}
