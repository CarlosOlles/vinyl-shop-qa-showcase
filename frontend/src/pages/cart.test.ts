/**
 * Unit tests for the cart page's logic: what it shows for a cart, which
 * quantities it accepts and what it announces after a change.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: an amount that differs from the API's (docs/api-conventions.md,
 *   section 4: the frontend never recomputes a total); a quantity the API would
 *   refuse being sent, or a valid one refused; a message that claims a change
 *   that did not happen; a discount code that has expired and looks as if it worked.
 * - Why this layer: all of it is logic over the API's answer and the typed text.
 *   The DOM wiring (`cart.ts`) is tested in cart.dom.test.ts and by Playwright.
 * - Real / mocked: everything is real, over hand-written carts; nothing is mocked.
 */
import { describe, expect, it } from 'vitest';
import type { Cart } from '../api/cart';
import { addedMessage } from '../components/add-to-cart';
import { cartView, discountCodeMessage, parseQuantity, quantityMessage } from './cart-view';

const cart: Cart = {
  id: '3f0b6c1e-8a4d-4f7e-9d2a-5b1c7e9a0d44',
  items: [
    {
      recordId: 42,
      artist: 'Miles Davis',
      title: 'Kind of Blue',
      price: '19.99',
      quantity: 3,
      lineTotal: '59.97',
    },
    {
      recordId: 7,
      artist: 'Camarón de la Isla',
      title: 'La leyenda del tiempo',
      price: '24.50',
      quantity: 1,
      lineTotal: '24.50',
    },
  ],
  subtotal: '84.47',
  discountCode: null,
  discountCodeExpired: false,
  discount: '0.00',
  total: '84.47',
};

// The total is not the subtotal minus the discount, so a page that calculates one of the
// three amounts shows another number.
const cartWithCode: Cart = {
  ...cart,
  discountCode: 'VINYL10',
  discount: '8.45',
  total: '70.00',
};

const cartWithExpiredCode: Cart = { ...cart, discountCode: 'SUMMER10', discountCodeExpired: true };

describe('cartView', () => {
  it('shows every line and the amounts the API sent', () => {
    expect(cartView(cart)).toEqual({
      kind: 'list',
      lines: [
        {
          recordId: 42,
          href: '/record.html?id=42',
          title: 'Kind of Blue',
          artist: 'Miles Davis',
          price: '€19.99',
          quantity: 3,
          lineTotal: '€59.97',
        },
        {
          recordId: 7,
          href: '/record.html?id=7',
          title: 'La leyenda del tiempo',
          artist: 'Camarón de la Isla',
          price: '€24.50',
          quantity: 1,
          lineTotal: '€24.50',
        },
      ],
      subtotal: '€84.47',
      discount: '€0.00',
      total: '€84.47',
      discountCode: null,
    });
  });

  // The API never sends a negative amount; the sign is the page's.
  it('shows the discount code with the three amounts the API sent', () => {
    expect(cartView(cartWithCode)).toMatchObject({
      subtotal: '€84.47',
      discount: '−€8.45',
      total: '€70.00',
      discountCode: { code: 'VINYL10', message: 'Discount code VINYL10 is applied.' },
    });
  });

  it('still shows a code that has expired, and says so', () => {
    expect(cartView(cartWithExpiredCode)).toMatchObject({
      discount: '€0.00',
      total: '€84.47',
      discountCode: {
        code: 'SUMMER10',
        message:
          'Discount code SUMMER10 has expired and takes nothing off. Remove it or apply another one.',
      },
    });
  });

  // A shopper cannot tell "no cart yet" from "a cart with nothing in it".
  it('shows the same empty message for no cart and for a cart without items', () => {
    const empty = { kind: 'empty', message: 'Your cart is empty.' };

    expect(cartView(null)).toEqual(empty);
    expect(cartView({ ...cart, items: [], total: '0.00' })).toEqual(empty);
  });
});

describe('parseQuantity', () => {
  it('accepts whole numbers from 1 to the largest the API can store', () => {
    expect(parseQuantity('1')).toBe(1);
    expect(parseQuantity('4')).toBe(4);
    expect(parseQuantity('2147483647')).toBe(2147483647);
  });

  // Edge cases: a cleared field, the boundaries, and a decimal (the API accepts
  // JSON integers only).
  it.each(['', ' ', '0', '-1', '1.5', '2147483648', 'two'])('refuses "%s"', (raw) => {
    expect(parseQuantity(raw)).toBeNull();
  });
});

describe('quantityMessage', () => {
  it('states the quantity and total the cart has now', () => {
    expect(quantityMessage(cart, 42, 'Kind of Blue')).toBe(
      'Kind of Blue: quantity 3. Cart total: €84.47.',
    );
  });

  // Edge case: the record was removed in another tab, so nothing was changed.
  it('says so when the record is no longer in the cart', () => {
    const message = 'Blue Train is no longer in your cart.';

    expect(quantityMessage(cart, 99, 'Blue Train')).toBe(message);
    expect(quantityMessage(null, 99, 'Blue Train')).toBe(message);
  });
});

describe('discountCodeMessage', () => {
  it('states the discount and the total after a code was applied', () => {
    expect(discountCodeMessage(cartWithCode)).toBe(
      'Discount code VINYL10 is applied. Discount: €8.45. Cart total: €70.00.',
    );
  });

  it('states the total after the code was removed', () => {
    expect(discountCodeMessage(cart)).toBe('Discount code removed. Cart total: €84.47.');
  });

  // Edge case: the answer was lost, and the cart already had this code, which has expired.
  it('does not claim that an expired code works', () => {
    expect(discountCodeMessage(cartWithExpiredCode)).toBe(
      'Discount code SUMMER10 has expired and takes nothing off. Remove it or apply another one.',
    );
  });

  // Edge case: the cart is gone, so there was nothing to put the code in.
  it('says that the cart is empty when there is none', () => {
    expect(discountCodeMessage(null)).toBe('Your cart is empty.');
  });
});

describe('addedMessage', () => {
  // The quantity makes a second add of the same record a different text, which a
  // screen reader announces; an unchanged status text would stay silent.
  it('states how many copies the cart has now', () => {
    expect(addedMessage(cart, 42)).toBe('Added. Copies in your cart: 3.');
  });
});
