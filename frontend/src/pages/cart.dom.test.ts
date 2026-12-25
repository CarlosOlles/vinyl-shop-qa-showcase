/**
 * Tests of the cart page's wiring: what the shopper sees, what is sent to the API and
 * where the focus goes when they change the cart.
 *
 * - Pyramid layer: unit, with an emulated DOM (Vitest and jsdom, `npm test`).
 * - Risk covered: a double click removes two records; an old answer puts an old
 *   quantity back on screen, or overwrites one being typed; a failed change looks
 *   like it worked, or a lost answer looks like nothing changed; after a quantity refused
 *   for lack of stock, the page shows an old cart or not the reason; the shopper leaves with
 *   a change that was never sent; the keyboard focus is lost when a line disappears; a
 *   refused discount code is not explained, or is lost and has to be typed again; sending
 *   the form twice shows an error for a code that was applied.
 * - Why this layer: these rules depend on events and on the order of the answers,
 *   which a test controls here and could only provoke in a browser. What the page
 *   says for a cart is tested without a DOM (cart.test.ts); the cart across real page
 *   loads in e2e/tests/cart.spec.ts, which also checks at night, with the real API, that
 *   a later success does not hide the error of a failed change.
 * - Real / mocked: the page, the cart store and the API client are real; `fetch` is a
 *   fake (test-support/fake-api.ts) and jsdom stands in for the browser.
 */
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  CART_ID,
  FakeApi,
  cart,
  cartItem,
  held,
  kindOfBlue,
  laLeyenda,
  offline,
  ok,
  problem,
  withCode,
  withExpiredCode,
} from '../../test-support/fake-api';
import {
  announced,
  click,
  closePage,
  control,
  enter,
  field,
  isBusy,
  mainText,
  openPage,
  rememberCart,
  showAgain,
  shownAsErrors,
} from '../../test-support/page';

const GET_CART = `GET /api/carts/${CART_ID}`;
const PUT_BLUE = `PUT /api/carts/${CART_ID}/items/42`;
const PUT_LEYENDA = `PUT /api/carts/${CART_ID}/items/7`;
const DELETE_BLUE = `DELETE /api/carts/${CART_ID}/items/42`;
const DELETE_LEYENDA = `DELETE /api/carts/${CART_ID}/items/7`;
const POST_CODE = `POST /api/carts/${CART_ID}/discount-code`;
const DELETE_CODE = `DELETE /api/carts/${CART_ID}/discount-code`;
const BLUE_QUANTITY = 'Quantity of Kind of Blue';
const LEYENDA_QUANTITY = 'Quantity of La leyenda del tiempo';

const oneBlue = cartItem(kindOfBlue, 1, '19.99');
const twoBlue = cartItem(kindOfBlue, 2, '39.98');
const threeBlue = cartItem(kindOfBlue, 3, '59.97');
const oneLeyenda = cartItem(laLeyenda, 1, '24.50');
const bothRecords = cart('44.49', oneBlue, oneLeyenda);

const CHANGE_NOT_SEEN =
  'The connection failed during a change. The cart below is the one saved in the shop now. If it is not right, change it again.';

let api: FakeApi;

beforeEach(() => {
  api = new FakeApi();
});

afterEach(() => {
  closePage(api);
});

/** Opens the cart page and waits until its loading message is gone. */
async function openCart(): Promise<void> {
  await openPage('/cart.html', api, () => import('./cart'));
  await vi.waitFor(() => {
    expect(mainText()).not.toContain('Loading cart…');
  });
}

async function openCartWithBothRecords(): Promise<void> {
  rememberCart();
  api.on(GET_CART, ok(bothRecords));
  await openCart();
}

function titles(): string[] {
  return [...document.querySelectorAll('main h2')].map((title) => title.textContent);
}

function amount(testId: string): string[] {
  return [...document.querySelectorAll(`[data-testid="${testId}"]`)].map(
    (node) => node.textContent,
  );
}

describe('opening the cart', () => {
  it('shows each record with its quantity and the amounts the API sent', async () => {
    rememberCart();
    api.on(GET_CART, ok(cart('64.48', twoBlue, oneLeyenda)));
    await openCart();

    expect(titles()).toEqual(['Kind of Blue', 'La leyenda del tiempo']);
    expect(control('Kind of Blue').getAttribute('href')).toBe('/record.html?id=42');
    expect(field(BLUE_QUANTITY).value).toBe('2');
    expect(amount('record-price')).toEqual(['€19.99 each', '€24.50 each']);
    expect(amount('line-total')).toEqual(['€39.98', '€24.50']);
    expect(amount('cart-total')).toEqual(['€64.48']);
    expect(control('Cart (3)').getAttribute('aria-current')).toBe('page');
    expect(isBusy()).toBe(false);
    // The header and the page both need the cart: one request serves them.
    expect(api.requests).toEqual([GET_CART]);
  });

  it('shows the empty cart, without asking the API, to a shopper who has none', async () => {
    await openCart();

    expect(mainText()).toContain('Your cart is empty.');
    expect(control('Browse the catalogue').getAttribute('href')).toBe('/');
    expect(api.requests).toEqual([]);
  });

  it('offers to try again when the cart cannot be loaded, and then shows it', async () => {
    rememberCart();
    api.on(GET_CART, offline, ok(bothRecords));
    await openCart();
    expect(announced('alert')).toEqual([
      'The cart could not be loaded. Check your connection and try again.',
    ]);
    control('Try again').focus();

    click('Try again');

    await vi.waitFor(() => {
      expect(titles()).toEqual(['Kind of Blue', 'La leyenda del tiempo']);
    });
    expect(announced('alert')).toEqual([]);
    // The button is gone; without this the focus would start again from the top.
    expect(document.activeElement?.textContent).toBe('Cart');
  });
});

describe('changing a quantity', () => {
  it('sends the new quantity and shows the amounts of the answer', async () => {
    await openCartWithBothRecords();
    api.on(PUT_BLUE, ok(cart('84.47', threeBlue, oneLeyenda)));
    const quantity = field(BLUE_QUANTITY);
    quantity.focus();

    enter(BLUE_QUANTITY, '3');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual(['Kind of Blue: quantity 3. Cart total: €84.47.']);
    });
    expect(api.changes()).toEqual([`${PUT_BLUE} {"quantity":3}`]);
    expect(amount('line-total')).toEqual(['€59.97', '€24.50']);
    expect(amount('cart-total')).toEqual(['€84.47']);
    expect(control('Cart (4)')).toBeDefined();
    // The line is updated, not built again, so the shopper can go on typing.
    expect(document.activeElement).toBe(quantity);
  });

  it('explains a quantity that is not valid and does not send it', async () => {
    await openCartWithBothRecords();
    api.on(PUT_BLUE, ok(cart('64.48', twoBlue, oneLeyenda)));

    enter(BLUE_QUANTITY, '0');

    const error = 'Enter a whole number, 1 or more. To take the record out, use Remove.';
    expect(announced('alert')).toEqual([error]);
    const quantity = field(BLUE_QUANTITY);
    expect(quantity.getAttribute('aria-invalid')).toBe('true');
    const description = quantity.getAttribute('aria-describedby') ?? '';
    expect(document.getElementById(description)?.textContent).toBe(error);

    enter(BLUE_QUANTITY, '2');

    expect(announced('alert')).toEqual([]);
    expect(quantity.hasAttribute('aria-invalid')).toBe(false);
    await vi.waitFor(() => {
      expect(amount('cart-total')).toEqual(['€64.48']);
    });
    expect(api.changes()).toEqual([`${PUT_BLUE} {"quantity":2}`]);
  });

  // Edge case: the shopper goes from 1 to 2 to 3 faster than the API answers. Showing
  // the answer for 2 would put the field back to 2 while 3 is on its way.
  it('shows only the latest of two quick changes', async () => {
    await openCartWithBothRecords();
    const second = held(ok(cart('84.47', threeBlue, oneLeyenda)));
    api.on(PUT_BLUE, ok(cart('64.48', twoBlue, oneLeyenda)), second.answer);

    enter(BLUE_QUANTITY, '2');
    enter(BLUE_QUANTITY, '3');

    // The header counts every confirmed cart, so it tells when the first answer is in.
    await vi.waitFor(() => {
      expect(control('Cart (3)')).toBeDefined();
    });
    expect(field(BLUE_QUANTITY).value).toBe('3');
    expect(amount('cart-total')).toEqual(['€44.49']);
    expect(announced('status')).toEqual([]);

    second.release();
    await vi.waitFor(() => {
      expect(announced('status')).toEqual(['Kind of Blue: quantity 3. Cart total: €84.47.']);
    });
    expect(field(BLUE_QUANTITY).value).toBe('3');
    expect(amount('cart-total')).toEqual(['€84.47']);
  });

  // Edge case: the same, but the older change fails. Showing the cart it left would put the
  // field back to 1 while 3 is on its way. The error must also outlive the success of the
  // newer change, or the shopper never learns that a change was lost.
  it('says that an older change failed without undoing the latest one', async () => {
    await openCartWithBothRecords();
    const second = held(ok(cart('84.47', threeBlue, oneLeyenda)));
    api.on(PUT_BLUE, problem(500, 'The shop is being repaired.'), second.answer);

    enter(BLUE_QUANTITY, '2');
    enter(BLUE_QUANTITY, '3');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual(['The shop is being repaired.']);
    });
    expect(field(BLUE_QUANTITY).value).toBe('3');

    second.release();
    await vi.waitFor(() => {
      expect(amount('cart-total')).toEqual(['€84.47']);
    });
    expect(field(BLUE_QUANTITY).value).toBe('3');
    expect(announced('status')).toEqual(['The shop is being repaired.']);
  });

  // Edge case: an error is kept while overlapping changes finish (above), so one that a
  // new change does not clear would stay for good and hide every later success.
  it('replaces the error of a failed change when a new change works', async () => {
    await openCartWithBothRecords();
    api.on(PUT_BLUE, offline, ok(cart('64.48', twoBlue, oneLeyenda)));
    const error = CHANGE_NOT_SEEN;

    enter(BLUE_QUANTITY, '2');
    await vi.waitFor(() => {
      expect(announced('status')).toEqual([error]);
    });
    expect(shownAsErrors()).toEqual([error]);

    enter(BLUE_QUANTITY, '2');
    await vi.waitFor(() => {
      expect(announced('status')).toEqual(['Kind of Blue: quantity 2. Cart total: €64.48.']);
    });
    expect(shownAsErrors()).toEqual([]);
  });

  it('leaves alone a quantity being typed in another line', async () => {
    await openCartWithBothRecords();
    api.on(PUT_BLUE, ok(cart('64.48', twoBlue, oneLeyenda)));

    enter(BLUE_QUANTITY, '2');
    // Typed but not left yet: the browser has reported no change.
    field(LEYENDA_QUANTITY).value = '12';

    await vi.waitFor(() => {
      expect(amount('cart-total')).toEqual(['€64.48']);
    });
    expect(field(LEYENDA_QUANTITY).value).toBe('12');
  });

  // Edge case: the first change worked but was never shown, because the second was
  // already waiting. After the second fails, the cart on screen must include the first.
  it('shows the last confirmed cart when the latest change fails', async () => {
    await openCartWithBothRecords();
    api
      .on(PUT_BLUE, ok(cart('64.48', twoBlue, oneLeyenda)))
      .on(PUT_LEYENDA, problem(500, 'The shop is being repaired.'));

    enter(BLUE_QUANTITY, '2');
    enter(LEYENDA_QUANTITY, '5');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual(['The shop is being repaired.']);
    });
    expect(field(BLUE_QUANTITY).value).toBe('2');
    expect(field(LEYENDA_QUANTITY).value).toBe('1');
    expect(amount('cart-total')).toEqual(['€64.48']);
  });

  // Edge cases: another tab has changed both lines since this page read the cart, so going
  // back to what was on screen would be wrong too. The title in the message is HTML: as
  // markup, the image would run its `onerror`.
  it('says why the shop refused a quantity and shows the cart as it really is', async () => {
    const refusal = 'Only 3 copies of "<img src="x" onerror="alert(1)">" are in stock.';
    await openCartWithBothRecords();
    api.on(PUT_BLUE, problem(409, refusal)).on(GET_CART, ok(cart('39.98', twoBlue)));
    const quantity = field(BLUE_QUANTITY);
    quantity.focus();

    enter(BLUE_QUANTITY, '4');

    await vi.waitFor(() => {
      expect(announced('alert')).toEqual([refusal]);
    });
    expect(shownAsErrors()).toEqual([refusal]);
    expect(document.querySelector('main img')).toBeNull();
    // In the line and not above the list, which is off the screen of a phone from the third
    // line on. The quantity shown is the real one, so the field is not marked as wrong.
    expect(
      document.getElementById(quantity.getAttribute('aria-describedby') ?? '')?.textContent,
    ).toBe(refusal);
    expect(quantity.hasAttribute('aria-invalid')).toBe(false);
    expect(titles()).toEqual(['Kind of Blue']);
    expect(quantity.value).toBe('2');
    expect(amount('line-total')).toEqual(['€39.98']);
    expect(amount('cart-total')).toEqual(['€39.98']);
    expect(control('Cart (2)')).toBeDefined();
    // The same field, so the shopper can type another quantity at once.
    expect(document.activeElement).toBe(quantity);
    expect(api.changes()).toEqual([`${PUT_BLUE} {"quantity":4}`]);

    api.on(PUT_BLUE, ok(cart('59.97', threeBlue)));
    enter(BLUE_QUANTITY, '3');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual(['Kind of Blue: quantity 3. Cart total: €59.97.']);
    });
    expect(shownAsErrors()).toEqual([]);
    expect(quantity.hasAttribute('aria-describedby')).toBe(false);
  });

  // Edge case: another tab has taken the record out, so its line goes away and the message
  // has nowhere to be but above the list.
  it('still says why a quantity was refused when its line is no longer in the cart', async () => {
    const refusal = 'Only 3 copies of "Kind of Blue" are in stock.';
    await openCartWithBothRecords();
    api.on(PUT_BLUE, problem(409, refusal)).on(GET_CART, ok(cart('24.50', oneLeyenda)));

    enter(BLUE_QUANTITY, '4');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual([refusal]);
    });
    expect(shownAsErrors()).toEqual([refusal]);
    expect(titles()).toEqual(['La leyenda del tiempo']);
  });

  // Edge case: the 404 does not say whether the record or the whole cart is gone, so the
  // cart is read to find out, and that read fails. The refused change was answered, so the
  // page must not say that it may have been saved, as it does when the answer is lost.
  it('says that the change failed when it is refused and the cart cannot be read', async () => {
    await openCartWithBothRecords();
    api.on(PUT_BLUE, problem(404, 'Not in the cart.')).on(GET_CART, offline);

    enter(BLUE_QUANTITY, '3');

    const error = 'The cart could not be changed. Check your connection and try again.';
    await vi.waitFor(() => {
      expect(announced('status')).toEqual([error]);
    });
    expect(shownAsErrors()).toEqual([error]);
    expect(titles()).toEqual(['Kind of Blue', 'La leyenda del tiempo']);
    expect(field(BLUE_QUANTITY).value).toBe('1');
    expect(field(LEYENDA_QUANTITY).value).toBe('1');
    expect(amount('cart-total')).toEqual(['€44.49']);
  });
});

// To the page, a request that never arrived and an answer that got lost are the same
// failure; what the cart holds when it is read again is what tells them apart.
describe('a change whose answer is lost', () => {
  it('shows the new quantity when the shop saved it', async () => {
    await openCartWithBothRecords();
    api.on(PUT_BLUE, offline).on(GET_CART, ok(cart('84.47', threeBlue, oneLeyenda)));

    enter(BLUE_QUANTITY, '3');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual(['Kind of Blue: quantity 3. Cart total: €84.47.']);
    });
    expect(field(BLUE_QUANTITY).value).toBe('3');
    expect(amount('cart-total')).toEqual(['€84.47']);
    expect(control('Cart (4)')).toBeDefined();
    expect(shownAsErrors()).toEqual([]);
    // Asked once: the change itself is not sent again.
    expect(api.changes()).toEqual([`${PUT_BLUE} {"quantity":3}`]);
  });

  it('shows the cart of the shop, with an error, when it does not have the change', async () => {
    await openCartWithBothRecords();
    // Another tab took the other record out: the cart shown is the one just read.
    api.on(PUT_BLUE, offline).on(GET_CART, ok(cart('19.99', oneBlue)));

    enter(BLUE_QUANTITY, '3');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual([CHANGE_NOT_SEEN]);
    });
    expect(shownAsErrors()).toEqual([CHANGE_NOT_SEEN]);
    expect(titles()).toEqual(['Kind of Blue']);
    expect(field(BLUE_QUANTITY).value).toBe('1');
    expect(amount('cart-total')).toEqual(['€19.99']);
  });

  it('says that it does not know when the cart cannot be read either', async () => {
    await openCartWithBothRecords();
    api.on(PUT_BLUE, offline).on(GET_CART, offline);

    enter(BLUE_QUANTITY, '3');

    const error =
      'The connection failed, so it is not certain that the change was saved. Reload the page to see your cart.';
    await vi.waitFor(() => {
      expect(announced('status')).toEqual([error]);
    });
    expect(shownAsErrors()).toEqual([error]);
  });

  it('takes the line out when the shop removed the record', async () => {
    await openCartWithBothRecords();
    api.on(DELETE_BLUE, offline).on(GET_CART, ok(cart('24.50', oneLeyenda)));

    click('Remove Kind of Blue from cart');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual(['Removed Kind of Blue from your cart.']);
    });
    expect(titles()).toEqual(['La leyenda del tiempo']);
  });
});

describe('leaving the page', () => {
  /** Whether the browser would ask the shopper before leaving. */
  function asksBeforeLeaving(): boolean {
    const event = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(event);
    return event.defaultPrevented;
  }

  // Changes are sent one at a time, so a second one waits in the page and is lost with it.
  // One that is on its way reaches the shop without the page: asking would only annoy.
  it('asks first while a change is waiting to be sent, and only then', async () => {
    await openCartWithBothRecords();
    const first = held(ok(cart('64.48', twoBlue, oneLeyenda)));
    const second = held(ok(cart('84.47', threeBlue, oneLeyenda)));
    api.on(PUT_BLUE, first.answer, second.answer);
    expect(asksBeforeLeaving()).toBe(false);

    enter(BLUE_QUANTITY, '2');
    await vi.waitFor(() => {
      expect(api.changes()).toHaveLength(1);
    });
    expect(asksBeforeLeaving()).toBe(false);

    enter(BLUE_QUANTITY, '3');
    expect(asksBeforeLeaving()).toBe(true);

    first.release();
    await vi.waitFor(() => {
      expect(api.changes()).toHaveLength(2);
    });
    expect(asksBeforeLeaving()).toBe(false);
    second.release();
    await vi.waitFor(() => {
      expect(amount('cart-total')).toEqual(['€84.47']);
    });
  });
});

describe('removing a record', () => {
  it('takes the line out, says so and moves the focus to the heading', async () => {
    await openCartWithBothRecords();
    api.on(DELETE_BLUE, ok(cart('24.50', oneLeyenda)));
    control('Remove Kind of Blue from cart').focus();

    click('Remove Kind of Blue from cart');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual(['Removed Kind of Blue from your cart.']);
    });
    expect(titles()).toEqual(['La leyenda del tiempo']);
    expect(amount('cart-total')).toEqual(['€24.50']);
    expect(document.activeElement?.textContent).toBe('Cart');
  });

  it('shows the empty cart after the last one', async () => {
    rememberCart();
    api.on(GET_CART, ok(cart('19.99', oneBlue))).on(DELETE_BLUE, ok(cart('0.00')));
    await openCart();

    click('Remove Kind of Blue from cart');

    await vi.waitFor(() => {
      expect(mainText()).toContain('Your cart is empty.');
    });
    expect(titles()).toEqual([]);
    expect(control('Cart (0)')).toBeDefined();
  });

  // Edge case: the first click of a double click removes a line, the next one moves up
  // under the pointer and gets the second click. The keyboard click at the end shows
  // that only that click is ignored, and that no other request was waiting.
  it('ignores the second click of a double click', async () => {
    await openCartWithBothRecords();
    api
      .on(DELETE_BLUE, ok(cart('24.50', oneLeyenda)))
      .on(DELETE_LEYENDA, ok(cart('0.00')), problem(404, 'Not in the cart.'));

    click('Remove Kind of Blue from cart', 1);
    await vi.waitFor(() => {
      expect(titles()).toEqual(['La leyenda del tiempo']);
    });
    click('Remove La leyenda del tiempo from cart', 2);
    click('Remove La leyenda del tiempo from cart', 0);

    await vi.waitFor(() => {
      expect(mainText()).toContain('Your cart is empty.');
    });
    expect(api.changes()).toEqual([DELETE_BLUE, DELETE_LEYENDA]);
  });
});

describe('the discount code', () => {
  const CODE = 'Discount code';
  const withVinyl10 = withCode(bothRecords, 'VINYL10', '4.45', '40.04');

  const APPLIED = 'Discount code VINYL10 is applied. Discount: €4.45. Cart total: €40.04.';
  const EMPTY = 'code must not be empty.';

  /** Changes the text of the field, as each key does. */
  function type(text: string): void {
    field(CODE).value = text;
    field(CODE).dispatchEvent(new Event('input', { bubbles: true }));
  }

  /** Types a code and sends the form. That Enter sends it too is up to the browser. */
  function applyCode(code: string): void {
    type(code);
    click('Apply code');
  }

  /** Subtotal, discount and total. */
  function amounts(): string[] {
    return ['cart-subtotal', 'cart-discount', 'cart-total'].flatMap(amount);
  }

  async function openCartWith(shown: typeof bothRecords): Promise<void> {
    rememberCart();
    api.on(GET_CART, ok(shown));
    await openCart();
  }

  it('is applied, announced and shown with the amounts of the answer', async () => {
    await openCartWithBothRecords();
    expect(amounts()).toEqual(['€44.49', '€0.00', '€44.49']);
    api.on(POST_CODE, ok(withVinyl10));
    const code = field(CODE);
    code.focus();

    applyCode(' vinyl10 ');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual([
        'Discount code VINYL10 is applied. Discount: €4.45. Cart total: €40.04.',
      ]);
    });
    expect(api.changes()).toEqual([`${POST_CODE} {"code":" vinyl10 "}`]);
    expect(amounts()).toEqual(['€44.49', '−€4.45', '€40.04']);
    expect(mainText()).toContain('Discount code VINYL10 is applied.');
    // Ready for another code, with the shopper still in the same field.
    expect(field(CODE)).toBe(code);
    expect(code.value).toBe('');
    expect(document.activeElement).toBe(code);
  });

  it('is still there when the page is opened again', async () => {
    await openCartWith(withVinyl10);

    expect(mainText()).toContain('Discount code VINYL10 is applied.');
    expect(amounts()).toEqual(['€44.49', '−€4.45', '€40.04']);
  });

  it('is shown with a message when it has expired in the cart', async () => {
    await openCartWith(withExpiredCode(bothRecords, 'SUMMER10'));

    const message =
      'Discount code SUMMER10 has expired and takes nothing off. Remove it or apply another one.';
    expect(shownAsErrors()).toEqual([message]);
    expect(amounts()).toEqual(['€44.49', '€0.00', '€44.49']);
    expect(control('Remove discount code SUMMER10')).toBeDefined();
  });

  // Edge cases: the cart keeps the code it had. The API quotes what was typed: as markup,
  // the image would run its `onerror`.
  it.each([
    { name: 'unknown', status: 404, reason: 'Discount code <img src="x"> was not found.' },
    { name: 'expired', status: 409, reason: 'Discount code SUMMER10 has expired.' },
    { name: 'empty', status: 400, reason: 'code must not be empty.' },
  ])('stays in the field with the reason when it is $name', async ({ status, reason }) => {
    await openCartWith(withVinyl10);
    api.on(
      POST_CODE,
      problem(status, reason),
      ok(withCode(bothRecords, 'VINYL15', '6.67', '37.82')),
    );
    const code = field(CODE);
    code.focus();

    applyCode('typed');

    await vi.waitFor(() => {
      expect(announced('alert')).toEqual([reason]);
    });
    expect(shownAsErrors()).toEqual([reason]);
    expect(document.querySelector('main img')).toBeNull();
    expect(code.value).toBe('typed');
    expect(code.getAttribute('aria-invalid')).toBe('true');
    expect(document.getElementById(code.getAttribute('aria-describedby') ?? '')?.textContent).toBe(
      reason,
    );
    expect(document.activeElement).toBe(code);
    expect(mainText()).toContain('Discount code VINYL10 is applied.');
    expect(amounts()).toEqual(['€44.49', '−€4.45', '€40.04']);

    applyCode('VINYL15');

    await vi.waitFor(() => {
      expect(mainText()).toContain('Discount code VINYL15 is applied.');
    });
    expect(shownAsErrors()).toEqual([]);
    expect(code.hasAttribute('aria-invalid')).toBe(false);
    expect(code.hasAttribute('aria-describedby')).toBe(false);
  });

  // Edge case: another tab has emptied the cart, so the form and its message are gone.
  it('is still explained when it is refused and the cart is now empty', async () => {
    await openCartWithBothRecords();
    const reason = 'Discount code NOPE was not found.';
    api.on(POST_CODE, problem(404, reason)).on(GET_CART, ok(cart('0.00')));

    applyCode('NOPE');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual([reason]);
    });
    expect(mainText()).toContain('Your cart is empty.');
  });

  // Not a refusal: the code may be good, so the field is not marked as wrong.
  it('stays in the field, not marked as wrong, when the shop fails', async () => {
    await openCartWithBothRecords();
    api.on(POST_CODE, problem(500, 'The shop is being repaired.'));

    applyCode('VINYL10');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual(['The shop is being repaired.']);
    });
    expect(field(CODE).value).toBe('VINYL10');
    expect(field(CODE).hasAttribute('aria-invalid')).toBe(false);
  });

  // Edge case: the shopper types another code before the answer to the first arrives.
  it('leaves alone another code that is being typed', async () => {
    await openCartWithBothRecords();
    const answer = held(ok(withVinyl10));
    api.on(POST_CODE, answer.answer);

    applyCode('VINYL10');
    field(CODE).value = 'VINYL1';
    answer.release();

    await vi.waitFor(() => {
      expect(mainText()).toContain('Discount code VINYL10 is applied.');
    });
    expect(field(CODE).value).toBe('VINYL1');
  });

  // Edge case: the page empties the field when the code is applied, so sending the form again
  // would send an empty code and replace the message with an error. In a browser, Enter in the
  // field is a click on the button with detail 0.
  it.each([
    { name: 'Enter again', detail: 0 },
    { name: 'another click', detail: 1 },
    { name: 'the second click of a double click', detail: 2 },
  ])('keeps its message when the emptied field is sent by $name', async ({ detail }) => {
    await openCartWithBothRecords();
    api.on(POST_CODE, ok(withVinyl10), problem(400, EMPTY));
    applyCode('VINYL10');
    await vi.waitFor(() => {
      expect(announced('status')).toEqual([APPLIED]);
    });

    click('Apply code', detail);

    // The page clears its messages as soon as it sends a code, so there is no need to wait.
    expect(announced('status')).toEqual([APPLIED]);
    expect(shownAsErrors()).toEqual([]);
    expect(field(CODE).hasAttribute('aria-invalid')).toBe(false);
    expect(api.changes()).toEqual([`${POST_CODE} {"code":"VINYL10"}`]);
  });

  it('is refused by the shop when it is empty on a page just opened', async () => {
    await openCartWithBothRecords();
    api.on(POST_CODE, problem(400, EMPTY));

    click('Apply code');

    await vi.waitFor(() => {
      expect(announced('alert')).toEqual([EMPTY]);
    });
    expect(api.changes()).toEqual([`${POST_CODE} {"code":""}`]);
  });

  // Edge case: after a code was applied, only an edit tells a field that the shopper left
  // empty from the one that the page emptied.
  it('is refused by the shop when the shopper types another one and deletes it', async () => {
    await openCartWithBothRecords();
    api.on(POST_CODE, ok(withVinyl10), problem(400, EMPTY));
    applyCode('VINYL10');
    await vi.waitFor(() => {
      expect(announced('status')).toEqual([APPLIED]);
    });

    type('V');
    type('');
    click('Apply code', 0);

    await vi.waitFor(() => {
      expect(announced('alert')).toEqual([EMPTY]);
    });
    expect(field(CODE).getAttribute('aria-invalid')).toBe('true');
    expect(api.changes()).toEqual([`${POST_CODE} {"code":"VINYL10"}`, `${POST_CODE} {"code":""}`]);
  });

  // Edge case: removing the code does not touch the field, so it is still the one that the
  // page emptied, and the message of the removal must stay too.
  it('can be applied again after it was removed, and an untouched field is not sent', async () => {
    await openCartWithBothRecords();
    api.on(POST_CODE, ok(withVinyl10)).on(DELETE_CODE, ok(bothRecords));
    const removed = 'Discount code removed. Cart total: €44.49.';
    applyCode('VINYL10');
    await vi.waitFor(() => {
      expect(announced('status')).toEqual([APPLIED]);
    });
    click('Remove discount code VINYL10');
    await vi.waitFor(() => {
      expect(announced('status')).toEqual([removed]);
    });

    click('Apply code', 0);

    expect(announced('status')).toEqual([removed]);
    expect(shownAsErrors()).toEqual([]);

    type('VINYL10');
    click('Apply code', 0);

    await vi.waitFor(() => {
      expect(announced('status')).toEqual([APPLIED]);
    });
    const applyVinyl10 = `${POST_CODE} {"code":"VINYL10"}`;
    expect(api.changes()).toEqual([applyVinyl10, DELETE_CODE, applyVinyl10]);
  });

  // Edge case: the second click comes before the answer, with the code still in the field.
  it('is sent once by a double click while the shop has not answered', async () => {
    await openCartWithBothRecords();
    const answer = held(ok(withVinyl10));
    api.on(POST_CODE, answer.answer);
    type('VINYL10');

    click('Apply code', 1);
    click('Apply code', 2);
    answer.release();

    await vi.waitFor(() => {
      expect(announced('status')).toEqual([APPLIED]);
    });
    expect(api.changes()).toEqual([`${POST_CODE} {"code":"VINYL10"}`]);
  });

  // Edge case: the browser repeats a key that is held, and each Enter would send the form
  // again. jsdom does not send a form with Enter, so this checks that the page cancels it.
  it.each([
    { name: 'field', find: () => field(CODE) },
    { name: 'button', find: () => control('Apply code') },
  ])('is not sent again while Enter is held in the $name', async ({ find }) => {
    await openCartWithBothRecords();
    const press = (key: string, repeat: boolean): boolean =>
      find().dispatchEvent(
        new KeyboardEvent('keydown', { key, repeat, bubbles: true, cancelable: true }),
      );

    expect(press('Enter', false)).toBe(true);
    expect(press('Enter', true)).toBe(false);
    // Holding any other key still types it.
    expect(press('A', true)).toBe(true);
  });

  // Edge case: the shopper corrects the code before the first answer arrives, so its
  // refusal is shown after the newer code was sent.
  it('takes away the error of an older code when a newer one is applied', async () => {
    await openCartWithBothRecords();
    const reason = 'Discount code NOPE was not found.';
    const newer = held(ok(withVinyl10));
    api.on(POST_CODE, problem(404, reason), newer.answer);

    applyCode('NOPE');
    applyCode('VINYL10');
    await vi.waitFor(() => {
      expect(announced('alert')).toEqual([reason]);
    });
    newer.release();

    await vi.waitFor(() => {
      expect(mainText()).toContain('Discount code VINYL10 is applied.');
    });
    expect(shownAsErrors()).toEqual([]);
    expect(field(CODE).hasAttribute('aria-invalid')).toBe(false);
    expect(field(CODE).hasAttribute('aria-describedby')).toBe(false);
  });

  it('is removed, and the focus goes to the heading', async () => {
    await openCartWith(withVinyl10);
    api.on(DELETE_CODE, ok(bothRecords));
    control('Remove discount code VINYL10').focus();

    click('Remove discount code VINYL10');

    await vi.waitFor(() => {
      expect(announced('status')).toEqual(['Discount code removed. Cart total: €44.49.']);
    });
    expect(amounts()).toEqual(['€44.49', '€0.00', '€44.49']);
    expect(mainText()).not.toContain('VINYL10');
    // The button is gone; without this the focus would start again from the top.
    expect(document.activeElement?.textContent).toBe('Cart');
  });
});

describe('coming back to the page', () => {
  it('loads the cart again when the browser restores the page from memory', async () => {
    rememberCart();
    api.on(GET_CART, ok(bothRecords), ok(cart('24.50', oneLeyenda)));
    await openCart();

    // The event of a normal page load, which has already read the cart.
    showAgain(false);
    expect(titles()).toEqual(['Kind of Blue', 'La leyenda del tiempo']);
    showAgain(true);

    await vi.waitFor(() => {
      expect(titles()).toEqual(['La leyenda del tiempo']);
    });
    expect(api.requests).toEqual([GET_CART, GET_CART]);
  });
});
