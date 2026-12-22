/**
 * The "Add to cart" button, used on every catalogue card and on the record page,
 * with a line under it that says what happened. Each click adds one copy; clicks
 * are queued by the cart store, so the button stays enabled and keeps the focus.
 *
 * Sold-out records can be added: stock is not checked in v1 (issue #12).
 */
import type { Cart } from '../api/cart';
import { errorMessage } from '../api/client';
import { element } from '../shared/dom';
import { cartStore } from '../state/cart-store';

/** What to announce after adding a record. */
export function addedMessage(cart: Cart, recordId: number): string {
  const quantity = cart.items.find((item) => item.recordId === recordId)?.quantity ?? 0;
  return `Added. Copies in your cart: ${String(quantity)}.`;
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
      status.textContent = errorMessage(
        error,
        'The record could not be added. Check your connection and try again.',
      );
    }
  };
  button.addEventListener('click', () => {
    void add();
  });
  return [button, status];
}
