/**
 * Tests of the catalogue page's wiring: which request an address leads to, what the
 * shopper sees for the answer, and how they recover from a failure.
 *
 * - Pyramid layer: unit, with an emulated DOM (Vitest and jsdom, `npm test`).
 * - Risk covered: the page asks for other records than its address says, or shows another
 *   order than the one it asked for; a card or a
 *   link shows the wrong record; a sold out record can be added to the cart; an answer with an error status is shown as records, or
 *   as nothing; text from the API, error messages included, runs as HTML; "Try again"
 *   does nothing, loses the keyboard focus, or leaves the page loading when it fails too.
 * - Why this layer: it is the code between the logic and the screen, and every answer
 *   can be prepared here. What to show for each answer is tested without a DOM
 *   (catalogue.test.ts); real links, reloads and Back in e2e/tests/navigation.spec.ts.
 *   "Try again" is also in e2e/tests/try-again.spec.ts, which proves that the page
 *   recovers with the real API but runs only at night; this one adds the focus.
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
  field,
  isBusy,
  mainText,
  openPage,
} from '../../test-support/page';
import type { Page, RecordSummary } from '../api/records';

let api: FakeApi;

beforeEach(() => {
  api = new FakeApi();
  api.on(
    'GET /api/records/facets',
    ok({ labels: [], styles: [], formats: [], minYear: null, maxYear: null }),
  );
});

afterEach(() => {
  closePage(api);
});

function openCatalogue(address: string): Promise<void> {
  return openPage(address, api, () => import('./catalogue'));
}

function page(
  content: RecordSummary[],
  overrides: Partial<Page<RecordSummary>> = {},
): Page<RecordSummary> {
  return {
    content,
    page: 0,
    size: 20,
    totalElements: content.length,
    totalPages: 1,
    ...overrides,
  };
}

function cards(): string[][] {
  return [...document.querySelectorAll('main li')].map((card) =>
    [...card.children].map((part) => part.textContent),
  );
}

it('asks for the page and the filters of the address and shows the records', async () => {
  const records = page([kindOfBlue, laLeyenda], { page: 1, totalElements: 42, totalPages: 3 });
  api.on('GET /api/records?page=1&style=Jazz', ok(records));

  await openCatalogue('/?style=Jazz&page=2');

  await vi.waitFor(() => {
    expect(cards()).toEqual([
      [
        'Kind of Blue',
        'Miles Davis',
        '1959 · Columbia · Jazz · LP',
        '€19.99',
        'In stock',
        'Add to cart',
        '',
      ],
      [
        'La leyenda del tiempo',
        'Camarón de la Isla',
        '1979 · Philips · Flamenco · LP',
        '€24.50',
        'Sold out',
      ],
    ]);
  });
  expect(mainText()).toContain('42 records');
  expect(mainText()).toContain('Page 2 of 3');
  expect(control('La leyenda del tiempo').getAttribute('href')).toBe('/record.html?id=7');
  expect(control('Previous page').getAttribute('href')).toBe('/?style=Jazz&page=1');
  expect(control('Next page').getAttribute('href')).toBe('/?style=Jazz&page=3');
});

it('asks for the order of the address, shows it and keeps it in the links', async () => {
  const records = page([kindOfBlue], { page: 1, totalElements: 42, totalPages: 3 });
  api.on('GET /api/records?page=1&style=Jazz&sort=PRICE_DESC', ok(records));

  await openCatalogue('/?style=Jazz&sort=PRICE_DESC&page=2');

  await vi.waitFor(() => {
    expect(control('Next page').getAttribute('href')).toBe('/?style=Jazz&sort=PRICE_DESC&page=3');
  });
  expect(field('Sort by').value).toBe('PRICE_DESC');
});

// Edge case: a hand-edited address. The API would answer 400, and the filters and the page
// next to the wrong order must still apply.
it('ignores an unknown order in the address', async () => {
  const records = page([kindOfBlue], { page: 1, totalElements: 42, totalPages: 3 });
  api.on('GET /api/records?page=1&style=Jazz', ok(records));

  await openCatalogue('/?style=Jazz&sort=CHEAPEST&page=2');

  await vi.waitFor(() => {
    expect(control('Next page').getAttribute('href')).toBe('/?style=Jazz&page=3');
  });
  expect(field('Sort by').value).toBe('');
  expect(announced('alert')).toEqual([]);
});

it('says that it is loading until the records arrive', async () => {
  const answer = held(ok(page([kindOfBlue])));
  api.on('GET /api/records?page=0', answer.answer);

  await openCatalogue('/');
  expect(announced('status')).toEqual(['Loading records…']);
  expect(isBusy()).toBe(true);

  answer.release();
  await vi.waitFor(() => {
    expect(control('Kind of Blue')).toBeDefined();
  });
  expect(announced('status')).toEqual([]);
  expect(isBusy()).toBe(false);
  // A single page: there is nowhere else to go, so there are no links.
  expect(mainText()).not.toContain('Previous page');
  expect(mainText()).not.toContain('Next page');
});

// Edge case: a title that is HTML. As markup, the image would fail to load and run its
// `onerror`; as text, the shopper just sees it.
it('shows text from the API as text, never as HTML', async () => {
  const title = '<img src="x" onerror="alert(1)">';
  api.on('GET /api/records?page=0', ok(page([{ ...kindOfBlue, title }])));

  await openCatalogue('/');

  await vi.waitFor(() => {
    expect(control(title)).toBeDefined();
  });
  expect(document.querySelector('main img')).toBeNull();
});

it('says that no record matches the filters', async () => {
  api.on('GET /api/records?page=0&style=Rock', ok(page([], { totalPages: 0 })));

  await openCatalogue('/?style=Rock');

  await vi.waitFor(() => {
    expect(mainText()).toContain('No records match your search and filters.');
  });
});

it('links to the last page from one that does not exist', async () => {
  api.on('GET /api/records?page=8', ok(page([], { page: 8, totalElements: 42, totalPages: 3 })));

  await openCatalogue('/?page=9');

  await vi.waitFor(() => {
    expect(control('Go to the last page').getAttribute('href')).toBe('/?page=3');
  });
});

// Edge case: only a hand-edited address can hold this range, and the API would refuse it.
it('asks to correct an impossible year range instead of asking the API', async () => {
  await openCatalogue('/?yearFrom=1980&yearTo=1970');

  expect(announced('alert')).toEqual(['Year from (1980) must not be greater than year to (1970).']);
  expect(mainText()).toContain('No records shown. Correct the years and apply again.');
  expect(api.requests).toEqual(['GET /api/records/facets']);
});

// Edge case: the request arrives, so `fetch` does not fail; only the status says that
// there are no records in the answer.
it('shows an error instead of records when the API answers with an error status', async () => {
  api.on('GET /api/records?page=0', problem(500, 'The records could not be read.'));

  await openCatalogue('/');

  await vi.waitFor(() => {
    expect(announced('alert')).toEqual(['The records could not be read.']);
  });
  expect(control('Try again')).toBeDefined();
  expect(cards()).toEqual([]);
  expect(isBusy()).toBe(false);
});

// Edge case: an error detail that holds HTML, for example in a value that it repeats. It has
// its own element, so the test of a record's title does not cover it.
it('shows the detail of an error as text, never as HTML', async () => {
  const detail = 'No records for <img src="x" onerror="alert(1)"> today.';
  api.on('GET /api/records?page=0', problem(400, detail));

  await openCatalogue('/');

  await vi.waitFor(() => {
    expect(announced('alert')).toEqual([detail]);
  });
  expect(document.querySelector('main img')).toBeNull();
});

it('offers to try again when the records cannot be loaded, and then shows them', async () => {
  api.on('GET /api/records?page=0', offline, ok(page([kindOfBlue])));
  await openCatalogue('/');
  await vi.waitFor(() => {
    expect(announced('alert')).toEqual([
      'The catalogue could not be loaded. Check your connection and try again.',
    ]);
  });
  control('Try again').focus();

  click('Try again');

  await vi.waitFor(() => {
    expect(control('Kind of Blue')).toBeDefined();
  });
  expect(announced('alert')).toEqual([]);
  // The button is gone; without this the focus would start again from the top.
  expect(document.activeElement?.textContent).toBe('Catalogue');
});

// Edge case: the second failure has another message, so the first error cannot pass for it.
it('shows the error and the button again when trying again fails too', async () => {
  api.on('GET /api/records?page=0', offline, problem(500, 'The records could not be read.'));
  await openCatalogue('/');
  await vi.waitFor(() => {
    expect(control('Try again')).toBeDefined();
  });

  click('Try again');

  await vi.waitFor(() => {
    expect(announced('alert')).toEqual(['The records could not be read.']);
  });
  expect(control('Try again')).toBeDefined();
  expect(announced('status')).toEqual([]);
  expect(isBusy()).toBe(false);
  expect(document.activeElement?.textContent).toBe('Catalogue');
});

// Edge case: the last copy. One less, and the card has no button (the first test).
it('adds the record of the card that was clicked', async () => {
  api
    .on('GET /api/records?page=0', ok(page([kindOfBlue, { ...laLeyenda, stock: 1 }])))
    .on('POST /api/carts', ok(cart('0.00')))
    .on(`POST /api/carts/${CART_ID}/items`, ok(cart('24.50', cartItem(laLeyenda, 1, '24.50'))));
  await openCatalogue('/');
  await vi.waitFor(() => {
    expect(control('Add to cart: La leyenda del tiempo')).toBeDefined();
  });

  click('Add to cart: La leyenda del tiempo');

  await vi.waitFor(() => {
    expect(announced('status')).toEqual(['Added. Copies in your cart: 1.']);
  });
  expect(api.changes()).toEqual([
    'POST /api/carts',
    `POST /api/carts/${CART_ID}/items {"recordId":7,"quantity":1}`,
  ]);
  expect(control('Cart (1)')).toBeDefined();
});
