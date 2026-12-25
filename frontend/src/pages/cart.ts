/**
 * Entry point of cart.html: the cart's lines, their quantities, the discount code and the
 * amounts.
 *
 * Decisions live in `cart-view.ts` and in the cart store; this module only builds
 * elements. A line's elements are kept while the record is in the cart, because
 * rebuilding them on every answer would take the focus, and a half-typed
 * quantity, away from the shopper. Text from the API is always set with
 * `textContent`, never `innerHTML` (docs/api-conventions.md, section 7).
 */
import type { Cart } from '../api/cart';
import { ApiError, errorMessage } from '../api/client';
import { renderHeader } from '../layout/header';
import { element, focusHeading, link } from '../shared/dom';
import { appRoot } from '../shared/page';
import { UnconfirmedChangeError, cartStore } from '../state/cart-store';
import {
  cartView,
  discountCodeMessage,
  parseQuantity,
  quantityMessage,
  type CartLineView,
  type DiscountCodeView,
} from './cart-view';

interface Row {
  item: HTMLLIElement;
  update: (line: CartLineView) => void;
}

const heading = element('h1', 'Cart');
heading.id = 'cart-heading';
// In the page before it has text, or screen readers may not announce it.
const notice = element('p', undefined, 'notice');
notice.setAttribute('role', 'status');
const region = element('section');
region.setAttribute('aria-labelledby', heading.id);

const rows = new Map<number, Row>();
const list = element('ul', undefined, 'cart-lines');
const discountCode = createDiscountCode();
const amounts = element('dl', undefined, 'cart-amounts');
const subtotalAmount = addAmount('Subtotal', 'cart-subtotal');
const discountAmount = addAmount('Discount', 'cart-discount');
const totalAmount = addAmount('Total', 'cart-total');

let latestChange = 0;

function notify(message: string, isError = false): void {
  notice.classList.toggle('error', isError);
  notice.textContent = message;
}

/** Adds a row to the amounts of the cart; returns the element for its value. */
function addAmount(name: string, id: string): HTMLElement {
  const amount = element('dd');
  // Amounts have no role or label a test could find them by.
  amount.dataset['testid'] = id;
  const row = element('div', undefined, id);
  row.append(element('dt', name), amount);
  amounts.append(row);
  return amount;
}

/** The form for a code and, when the cart has one, the code with a button to remove it. */
function createDiscountCode(): {
  section: HTMLElement;
  update: (code: DiscountCodeView | null) => void;
} {
  const input = element('input');
  input.type = 'text';
  input.id = 'discount-code';
  input.autocomplete = 'off';
  // For the keyboard of a phone. The API accepts small letters too.
  input.setAttribute('autocapitalize', 'characters');
  const label = element('label', 'Discount code');
  label.htmlFor = input.id;
  const apply = element('button', 'Apply code');
  apply.type = 'submit';
  const inputError = element('p', undefined, 'error');
  inputError.id = `${input.id}-error`;
  inputError.setAttribute('role', 'alert');
  const form = element('form');
  form.append(label, input, apply, inputError);

  const message = element('p');
  const remove = element('button', 'Remove');
  remove.type = 'button';
  const applied = element('div', undefined, 'applied-code');
  applied.append(message, remove);
  const section = element('div', undefined, 'discount-code');
  section.append(form);

  function showInputError(reason: string | null): void {
    inputError.textContent = reason ?? '';
    if (reason === null) {
      input.removeAttribute('aria-describedby');
      input.removeAttribute('aria-invalid');
    } else {
      input.setAttribute('aria-describedby', inputError.id);
      input.setAttribute('aria-invalid', 'true');
    }
  }

  // The page empties the field when a code is applied. Sending it again then, with a second
  // Enter for example, would show an error for a code that was applied. A field that the
  // shopper left empty is sent: the API has the message for it.
  let emptiedByPage = false;
  input.addEventListener('input', () => {
    emptiedByPage = false;
  });

  // Until the answer arrives the field still has the code, and a double click or a held
  // Enter would send it again.
  apply.addEventListener('click', (event) => {
    if (event.detail > 1) event.preventDefault();
  });
  form.addEventListener('keydown', (event) => {
    if (event.key === 'Enter' && event.repeat) event.preventDefault();
  });
  form.addEventListener('submit', (event) => {
    event.preventDefault();
    if (emptiedByPage) return;
    showInputError(null);
    // Sent as typed, also when it is empty: the API has the rules and explains a refusal.
    const code = input.value;
    void change(
      async () => {
        const cart = await cartStore.applyDiscountCode(code);
        // The refusal of an older code can arrive after this one was sent.
        showInputError(null);
        // Any other text is a new code that the shopper is typing.
        if (input.value === code) {
          input.value = '';
          emptiedByPage = true;
        }
        return cart;
      },
      discountCodeMessage,
      (reason) => {
        // Another tab may have emptied the cart, and the form is gone.
        if (form.isConnected) showInputError(reason);
        else notify(reason, true);
      },
    );
  });
  remove.addEventListener('click', () => {
    void change(() => cartStore.removeDiscountCode(), discountCodeMessage);
  });

  return {
    section,
    update(code) {
      if (code === null) {
        applied.remove();
        return;
      }
      message.textContent = code.message;
      message.classList.toggle('error', code.isExpired);
      // Starts with the visible text, like the buttons of the lines.
      remove.setAttribute('aria-label', `Remove discount code ${code.code}`);
      // Only when it is not there yet: moving the button would drop the focus.
      if (!applied.isConnected) section.append(applied);
    },
  };
}

function createRow(line: CartLineView): Row {
  const { recordId, title } = line;
  const name = element('h2');
  name.append(link(line.href, title));
  const price = element('p');
  price.dataset['testid'] = 'record-price';
  const record = element('div', undefined, 'record');
  record.append(name, element('p', line.artist), price);

  const input = element('input');
  input.type = 'number';
  input.min = '1';
  input.step = '1';
  input.id = `quantity-${String(recordId)}`;
  const label = element('label', 'Quantity');
  label.htmlFor = input.id;
  label.append(element('span', ` of ${title}`, 'visually-hidden'));
  // One item of the line, so that a narrow screen cannot put them on different rows.
  const quantityField = element('div', undefined, 'quantity');
  quantityField.append(label, input);
  const inputError = element('p', undefined, 'error');
  inputError.id = `${input.id}-error`;
  inputError.setAttribute('role', 'alert');

  const lineTotal = element('p', undefined, 'line-total');
  lineTotal.dataset['testid'] = 'line-total';
  const remove = element('button', 'Remove');
  remove.type = 'button';
  // Starts with the visible text, so voice control finds it (WCAG 2.5.3).
  remove.setAttribute('aria-label', `Remove ${title} from cart`);

  // The field's text when it was last sent or shown: any other text is an edit
  // in progress, which the answer to another change must not overwrite.
  let settledText = '';

  /** @param isInvalid whether the message is about the text that is in the field now */
  function showInputError(message: string | null, isInvalid = message !== null): void {
    inputError.textContent = message ?? '';
    if (message === null) input.removeAttribute('aria-describedby');
    else input.setAttribute('aria-describedby', inputError.id);
    if (isInvalid) input.setAttribute('aria-invalid', 'true');
    else input.removeAttribute('aria-invalid');
  }

  /**
   * Says next to the field why the shop refused a quantity: on a phone, the notice above
   * the list can be off the screen. The field already shows the real quantity again.
   */
  function showRefusal(message: string): void {
    // Another tab may have taken the record out, and its line is gone.
    if (item.isConnected) showInputError(message, false);
    else notify(message, true);
  }

  input.addEventListener('change', () => {
    const quantity = parseQuantity(input.value);
    if (quantity === null) {
      showInputError('Enter a whole number, 1 or more. To take the record out, use Remove.');
      return;
    }
    showInputError(null);
    settledText = input.value;
    void change(
      () => cartStore.setQuantity(recordId, quantity),
      (cart) => quantityMessage(cart, recordId, title),
      showRefusal,
    );
  });
  remove.addEventListener('click', (event) => {
    // The second click of a double click: by then the next record's button may be
    // under the pointer, and it would be removed too. Keyboard clicks have detail 0.
    if (event.detail > 1) return;
    void change(
      () => cartStore.remove(recordId),
      () => `Removed ${title} from your cart.`,
    );
  });

  const item = element('li', undefined, 'cart-line');
  item.append(record, quantityField, lineTotal, remove, inputError);
  return {
    item,
    update(current) {
      price.textContent = `${current.price} each`;
      lineTotal.textContent = current.lineTotal;
      if (input.value === settledText) {
        settledText = String(current.quantity);
        input.value = settledText;
      }
    },
  };
}

function showLines(lines: CartLineView[]): void {
  const kept = new Set(lines.map((line) => line.recordId));
  for (const [recordId, row] of rows) {
    if (!kept.has(recordId)) {
      row.item.remove();
      rows.delete(recordId);
    }
  }
  for (const line of lines) {
    let row = rows.get(line.recordId);
    if (row === undefined) {
      row = createRow(line);
      rows.set(line.recordId, row);
      list.append(row.item);
    }
    row.update(line);
  }
}

function showCart(cart: Cart | null): void {
  const focused = document.activeElement;
  const view = cartView(cart);
  if (view.kind === 'empty') {
    showLines([]);
    region.replaceChildren(element('p', view.message), link('/', 'Browse the catalogue'));
  } else {
    showLines(view.lines);
    discountCode.update(view.discountCode);
    subtotalAmount.textContent = view.subtotal;
    discountAmount.textContent = view.discount;
    totalAmount.textContent = view.total;
    // Only when they are not there yet: moving the list would drop the focus.
    if (!region.contains(list)) region.replaceChildren(list, discountCode.section, amounts);
  }
  if (focused !== null && !focused.isConnected) focusHeading(heading);
}

/**
 * Runs a change, then shows the cart it left and announces it.
 *
 * @param showRefusal says why the shop refused the change; other errors go to the notice
 */
async function change(
  action: () => Promise<Cart | null>,
  describe: (cart: Cart | null) => string,
  showRefusal?: (message: string) => void,
): Promise<void> {
  latestChange += 1;
  const thisChange = latestChange;
  notify('');
  try {
    const cart = await action();
    // Answers arrive in order; with a newer change on its way, showing this one
    // would put an old quantity back in the field for a moment.
    if (thisChange === latestChange) {
      showCart(cart);
      // An error here is from an older change that overlapped this one; the
      // shopper must still learn that it was lost.
      if (!notice.classList.contains('error')) notify(describe(cart));
    }
  } catch (error: unknown) {
    // Not the last cart shown: a change before this one may have succeeded
    // without being shown, because this one was already waiting.
    if (thisChange === latestChange) showCart(cartStore.lastConfirmed());
    if (showRefusal !== undefined && error instanceof ApiError && error.status < 500) {
      showRefusal(error.detail);
    } else {
      notify(changeErrorMessage(error), true);
    }
  }
}

/** Never says that nothing changed when the answer is missing: the shop may have saved it. */
function changeErrorMessage(error: unknown): string {
  if (error instanceof UnconfirmedChangeError) {
    return error.cart === undefined
      ? 'The connection failed, so it is not certain that the change was saved. Reload the page to see your cart.'
      : 'The connection failed during a change. The cart below is the one saved in the shop now. If it is not right, change it again.';
  }
  return errorMessage(error, 'The cart could not be changed. Check your connection and try again.');
}

function errorContent(error: unknown): HTMLElement[] {
  const message = element(
    'p',
    errorMessage(error, 'The cart could not be loaded. Check your connection and try again.'),
    'error',
  );
  message.setAttribute('role', 'alert');
  const retry = element('button', 'Try again');
  retry.type = 'button';
  retry.addEventListener('click', () => {
    focusHeading(heading);
    void load();
  });
  return [message, retry];
}

async function load(): Promise<void> {
  const loading = element('p', 'Loading cart…');
  loading.setAttribute('role', 'status');
  notify('');
  region.setAttribute('aria-busy', 'true');
  region.replaceChildren(loading);
  try {
    showCart(await cartStore.load());
  } catch (error: unknown) {
    region.replaceChildren(...errorContent(error));
  }
  region.removeAttribute('aria-busy');
}

renderHeader();
appRoot().replaceChildren(heading, notice, region);
void load();
// "Back" can restore this page as it was left, with an old cart (see header.ts).
addEventListener('pageshow', (event) => {
  if (event.persisted) void load();
});
