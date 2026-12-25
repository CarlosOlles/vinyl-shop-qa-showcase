/**
 * Tests of the record page's wiring: the record its address names, the states without
 * a record, and how the shopper recovers from a failure.
 *
 * - Pyramid layer: unit, with an emulated DOM (Vitest and jsdom, `npm test`).
 * - Risk covered: a wrong link looks like a broken shop; a sold out record can be added to
 *   the cart; "Try again" does nothing,
 *   loses the keyboard focus, or leaves the page loading when it fails too; nobody is
 *   told that the record is loading; the tab keeps the title of something else; an
 *   error message from the API runs as HTML.
 * - Why this layer: it is the code between the logic and the screen, and every answer
 *   can be prepared here. What to show for each answer is tested without a DOM
 *   (record-detail.test.ts); deep links and reloads in e2e/tests/navigation.spec.ts.
 * - Real / mocked: the page and everything below it are real except `fetch`, a fake
 *   (test-support/fake-api.ts); jsdom stands in for the browser.
 */
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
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
} from '../../test-support/fake-api';
import {
  announced,
  click,
  closePage,
  control,
  isBusy,
  mainText,
  openPage,
  rememberCart,
} from '../../test-support/page';

let api: FakeApi;

beforeEach(() => {
  api = new FakeApi();
});

afterEach(() => {
  closePage(api);
});

/** Opens the page and waits until its loading message is gone. */
async function openRecord(address: string): Promise<void> {
  await openPage(address, api, () => import('./record-detail'));
  await vi.waitFor(() => {
    expect(mainText()).not.toContain('Loading record…');
  });
}

function heading(): string | undefined {
  return document.querySelector('h1')?.textContent;
}

it('shows the record of the address and adds it to the cart', async () => {
  rememberCart();
  api
    .on('GET /api/records/42', ok(kindOfBlue))
    .on(`GET /api/carts/${CART_ID}`, ok(cart('19.99', cartItem(kindOfBlue, 1, '19.99'))))
    .on(`POST /api/carts/${CART_ID}/items`, ok(cart('39.98', cartItem(kindOfBlue, 2, '39.98'))));

  await openRecord('/record.html?id=42');

  expect(document.title).toBe('Kind of Blue by Miles Davis | Vinyl Shop');
  expect(heading()).toBe('Kind of Blue');
  expect(isBusy()).toBe(false);
  expect(mainText()).toContain('Miles Davis');
  expect(mainText()).toContain('€19.99');
  const terms = [...document.querySelectorAll('dt')].map(
    (term) => `${term.textContent}: ${term.nextElementSibling?.textContent ?? ''}`,
  );
  expect(terms).toEqual([
    'Year: 1959',
    'Label: Columbia',
    'Style: Jazz',
    'Format: LP',
    'Availability: In stock (3 available)',
  ]);

  click('Add to cart: Kind of Blue');

  await vi.waitFor(() => {
    expect(announced('status')).toEqual(['Added. Copies in your cart: 2.']);
  });
  expect(api.changes()).toEqual([`POST /api/carts/${CART_ID}/items {"recordId":42,"quantity":1}`]);
});

it('says that a record is sold out and has no button to add it', async () => {
  api.on('GET /api/records/7', ok(laLeyenda));

  await openRecord('/record.html?id=7');

  expect(heading()).toBe('La leyenda del tiempo');
  const availability = [...document.querySelectorAll('dt')].find(
    (term) => term.textContent === 'Availability',
  );
  expect(availability?.nextElementSibling?.textContent).toBe('Sold out');
  expect(document.querySelectorAll('main button')).toHaveLength(0);
});

it('says that it is loading until the record arrives', async () => {
  const answer = held(ok(kindOfBlue));
  api.on('GET /api/records/42', answer.answer);

  // Not `openRecord`, which waits until the loading message is gone.
  await openPage('/record.html?id=42', api, () => import('./record-detail'));
  expect(announced('status')).toEqual(['Loading record…']);
  expect(isBusy()).toBe(true);

  answer.release();
  await vi.waitFor(() => {
    expect(heading()).toBe('Kind of Blue');
  });
  expect(announced('status')).toEqual([]);
  expect(isBusy()).toBe(false);
});

it('says that a record does not exist and leads back to the catalogue', async () => {
  api.on('GET /api/records/999', problem(404, 'Record 999 does not exist.'));

  await openRecord('/record.html?id=999');

  expect(heading()).toBe('Record not found');
  expect(document.title).toBe('Record not found | Vinyl Shop');
  expect(control('Back to the catalogue').getAttribute('href')).toBe('/');
});

// Edge case: an error detail that holds HTML. As markup, the image would fail to load and
// run its `onerror`; as text, the shopper just sees it.
it('shows the detail of an error as text, never as HTML', async () => {
  const detail = 'No record for <img src="x" onerror="alert(1)"> today.';
  api.on('GET /api/records/42', problem(400, detail));

  await openRecord('/record.html?id=42');

  expect(announced('alert')).toEqual([detail]);
  expect(document.querySelector('main img')).toBeNull();
});

it('offers to try again when the record cannot be loaded, and then shows it', async () => {
  api.on('GET /api/records/42', offline, ok(kindOfBlue));
  await openRecord('/record.html?id=42');
  expect(announced('alert')).toEqual([
    'The record could not be loaded. Check your connection and try again.',
  ]);

  click('Try again');

  await vi.waitFor(() => {
    // Here the heading is part of what is loaded, so the focus can only move to it
    // once the record is on screen.
    expect(document.activeElement?.textContent).toBe('Kind of Blue');
  });
  expect(announced('alert')).toEqual([]);
});

// Edge case: the second failure has another message, so the first error cannot pass for it.
it('shows the error and the button again when trying again fails too', async () => {
  api.on('GET /api/records/42', offline, problem(500, 'The record could not be read.'));
  await openRecord('/record.html?id=42');

  click('Try again');

  await vi.waitFor(() => {
    // The heading of the error, which is new after each attempt.
    expect(document.activeElement?.textContent).toBe('Record');
  });
  expect(announced('alert')).toEqual(['The record could not be read.']);
  expect(control('Try again')).toBeDefined();
  expect(announced('status')).toEqual([]);
  expect(isBusy()).toBe(false);
});
