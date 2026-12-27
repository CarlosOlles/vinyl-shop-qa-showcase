/**
 * Tests of the filter form's wiring: what it shows for an address, and the address it
 * opens when the shopper applies it.
 *
 * - Pyramid layer: unit, with an emulated DOM (Vitest and jsdom, `npm test`).
 * - Risk covered: a control says "Any" while its filter applies, so the next Apply
 *   drops it; the options arriving late undo a choice; a year mistake is sent, or is
 *   not explained; the search stops working, or drops the active filters, because its
 *   options did not load; a new filter keeps the page number of the old results, which
 *   the new ones may not have; the page and the API know different formats, so choosing
 *   one of them filters nothing or is refused; the same for the orders, or the control
 *   shows another order than the one of the results; a control lets the browser put
 *   back an old value on Back.
 * - Why this layer: many of these cases depend on when the options arrive, or on their
 *   not arriving, which a test controls here. The formats and the orders are compared with
 *   the contract here because that only needs to read files: a browser would add nothing, and
 *   could not show a format that only the page knows. The mapping between filters
 *   and address is tested without a DOM (query.test.ts); that the browser really opens
 *   the address, and what it puts back into the form on Back, in
 *   e2e/tests/filters.spec.ts.
 * - Real / mocked: the form and the API client are real. `fetch` is a fake
 *   (test-support/fake-api.ts), jsdom stands in for the browser, and `location` is
 *   replaced to record the address, because jsdom does not navigate. The formats of the
 *   API contract are read from docs/openapi.yaml, and the ones the page knows from the
 *   source of state/query.ts, which does not export them (test-support/formats.ts).
 */
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import { FakeApi, held, offline, ok } from '../../test-support/fake-api';
import { contractFormats, contractSorts, pageFormats } from '../../test-support/formats';
import {
  announced,
  click,
  closePage,
  control,
  enter,
  field,
  mainText,
  openPage,
  showAgain,
} from '../../test-support/page';
import type { RecordFilters } from '../api/records';

const GET_FACETS = 'GET /api/records/facets';
const YEARS_HINT = 'Release years in the catalogue: 1955 to 2016.';
const facets = {
  labels: ['Blue Note', 'Columbia'],
  styles: ['Jazz', 'Rock'],
  formats: ['LP', 'EP', 'SINGLE'],
  minYear: 1955,
  maxYear: 2016,
};

let api: FakeApi;
let openedAddresses: string[];
/** Submits the form left to the browser, which would load the page again by itself. */
let browserSubmits: number;

beforeEach(() => {
  api = new FakeApi();
  api.on(GET_FACETS, ok(facets));
  openedAddresses = [];
  browserSubmits = 0;
});

afterEach(() => {
  closePage(api);
});

/** Shows the form for `filters`, without waiting for the options. */
async function openForm(filters: RecordFilters, address = '/'): Promise<void> {
  await openPage(address, api, async () => {
    const { filterForm } = await import('./filters');
    const form = filterForm(filters);
    document.querySelector('main')?.append(form);
    // Runs after the form's own listener, so it sees what that one decided.
    form.addEventListener('submit', (event) => {
      if (!event.defaultPrevented) browserSubmits += 1;
    });
  });
  vi.stubGlobal('location', {
    search: location.search,
    assign: (address: string) => {
      openedAddresses.push(address);
    },
  });
}

async function optionsArrive(): Promise<void> {
  await vi.waitFor(() => {
    expect(mainText()).toContain(YEARS_HINT);
  });
}

function options(label: string): string[] {
  return [...field(label).querySelectorAll('option')].map((option) => option.textContent);
}

/** The text of the order the control shows. */
function shownOrder(): string | undefined {
  return field('Sort by').querySelector<HTMLOptionElement>('option:checked')?.textContent;
}

it('shows the filters that apply, before and after the options arrive', async () => {
  const answer = held(ok(facets));
  api.on(GET_FACETS, answer.answer);
  await openForm({ q: 'blue', yearFrom: 1959, label: 'Columbia', format: 'LP' });

  const values = (): string[] =>
    ['Search artist or title', 'Year from', 'Year to', 'Label', 'Style', 'Format'].map(
      (label) => field(label).value,
    );
  expect(values()).toEqual(['blue', '1959', '', 'Columbia', '', 'LP']);
  expect(options('Label')).toEqual(['Any', 'Columbia']);

  answer.release();
  await optionsArrive();
  expect(values()).toEqual(['blue', '1959', '', 'Columbia', '', 'LP']);
  expect(options('Label')).toEqual(['Any', 'Blue Note', 'Columbia']);
  expect(options('Style')).toEqual(['Any', 'Jazz', 'Rock']);
});

// Edge case: on a slow connection the shopper sets a filter back to "Any" before the
// options arrive. Filling the list must not bring the old filter back.
it('keeps a choice made before the options arrive', async () => {
  const answer = held(ok(facets));
  api.on(GET_FACETS, answer.answer);
  await openForm({ label: 'Columbia' });

  field('Label').value = '';
  answer.release();
  await optionsArrive();

  expect(field('Label').value).toBe('');
});

it('opens the address that holds what was typed and chosen', async () => {
  await openForm({});
  await optionsArrive();
  field('Search artist or title').value = '  miles davis ';
  field('Year to').value = '1960';
  field('Style').value = 'Jazz';

  click('Apply');

  expect(openedAddresses).toEqual(['/?q=miles+davis&yearTo=1960&style=Jazz']);
});

// Edge case: the new results may have fewer pages than the one the shopper is on.
it('goes back to the first page when a filter changes', async () => {
  await openForm({ style: 'Jazz' }, '/?style=Jazz&page=2');
  await optionsArrive();
  field('Label').value = 'Columbia';

  click('Apply');

  expect(openedAddresses).toEqual(['/?label=Columbia&style=Jazz']);
});

// The page drops a format it does not know, so one added only to the API could be chosen
// but would filter nothing, and one added only to the page would be sent and refused.
it('knows exactly the formats of the API contract', () => {
  expect(pageFormats().toSorted()).toEqual(contractFormats().toSorted());
});

it('offers every format of the API contract and applies the chosen one', async () => {
  const formats = contractFormats();
  api.on(GET_FACETS, ok({ ...facets, formats }));
  await openForm({});
  await optionsArrive();
  expect(options('Format')).toEqual(['Any', ...formats]);

  for (const format of formats) {
    field('Format').value = format;
    click('Apply');
  }

  expect(openedAddresses).toEqual(formats.map((format) => `/?format=${format}`));
});

it('explains years in the wrong order, marks both fields and applies nothing', async () => {
  await openForm({});
  await optionsArrive();
  field('Year from').value = '1980';
  field('Year to').value = '1970';

  click('Apply');

  expect(announced('alert')).toEqual(['Year from (1980) must not be greater than year to (1970).']);
  expect(document.activeElement).toBe(field('Year from'));
  expect(field('Year from').getAttribute('aria-invalid')).toBe('true');
  expect(field('Year to').getAttribute('aria-invalid')).toBe('true');
  // Neither the form nor the browser opens an address, so the list stays as it was.
  expect(openedAddresses).toEqual([]);
  expect(browserSubmits).toBe(0);
});

it('explains a year that is not valid, goes to its field and applies nothing', async () => {
  await openForm({});
  await optionsArrive();
  field('Year to').value = 'sixty';

  click('Apply');

  expect(announced('alert')).toEqual([
    'Enter years as numbers of up to four digits, for example 1975.',
  ]);
  expect(document.activeElement).toBe(field('Year to'));
  expect(field('Year to').getAttribute('aria-invalid')).toBe('true');
  expect(field('Year from').getAttribute('aria-invalid')).toBe('false');
  expect(openedAddresses).toEqual([]);
  expect(browserSubmits).toBe(0);

  field('Year to').value = '1960';
  click('Apply');

  expect(announced('alert')).toEqual([]);
  expect(openedAddresses).toEqual(['/?yearTo=1960']);
});

it('still searches when the options cannot be loaded', async () => {
  api.on(GET_FACETS, offline);
  await openForm({});
  await vi.waitFor(() => {
    expect(announced('status')).toEqual([
      'The label, style and format options could not be loaded. Reload the page to try again.',
    ]);
  });
  field('Search artist or title').value = 'coltrane';

  click('Apply');

  expect(openedAddresses).toEqual(['/?q=coltrane']);
});

// Edge case: without the options, each list only has the active value to offer. Losing it
// would drop that filter from the next search without a word.
it('keeps the active filters when the options cannot be loaded and another is added', async () => {
  api.on(GET_FACETS, offline);
  await openForm({ yearFrom: 1959, label: 'Columbia', style: 'Jazz', format: 'LP' });
  await vi.waitFor(() => {
    expect(announced('status')).toEqual([
      'The label, style and format options could not be loaded. Reload the page to try again.',
    ]);
  });
  field('Search artist or title').value = 'miles';

  click('Apply');

  expect(openedAddresses).toEqual(['/?q=miles&yearFrom=1959&label=Columbia&style=Jazz&format=LP']);
});

// The options are written out: a value under the wrong text would sort the other way round.
it('offers the orders of the API and opens the address of the chosen one', async () => {
  const addresses = {
    'Default order': '/',
    'Price: low to high': '/?sort=PRICE_ASC',
    'Price: high to low': '/?sort=PRICE_DESC',
    'Year: old to new': '/?sort=YEAR_ASC',
    'Year: new to old': '/?sort=YEAR_DESC',
    'Newly added': '/?sort=NEWEST',
  };
  await openForm({});
  expect(shownOrder()).toBe('Default order');
  expect(options('Sort by')).toEqual(Object.keys(addresses));

  for (const option of field('Sort by').querySelectorAll('option')) {
    field('Sort by').value = option.value;
    click('Apply');
  }

  expect(openedAddresses).toEqual(Object.values(addresses));
});

// An order added only to the API would not be offered, and one renamed there would be
// refused.
it('offers exactly the orders of the API contract', async () => {
  await openForm({});

  const values = [...field('Sort by').querySelectorAll('option')].map((option) => option.value);
  expect(values.toSorted()).toEqual(['', ...contractSorts()].toSorted());
});

// Edge case: WCAG 3.2.2, choosing an option must not change the page by surprise.
it('changes the order only when it is applied, from the first page and with the filters', async () => {
  await openForm(
    { q: 'miles', style: 'Jazz', sort: 'PRICE_ASC' },
    '/?q=miles&style=Jazz&sort=PRICE_ASC&page=2',
  );
  await optionsArrive();
  expect(shownOrder()).toBe('Price: low to high');

  enter('Sort by', 'YEAR_DESC');
  expect(openedAddresses).toEqual([]);

  click('Apply');
  expect(openedAddresses).toEqual(['/?q=miles&style=Jazz&sort=YEAR_DESC']);
});

it('goes back to the default order with the search and the filters, or alone', async () => {
  await openForm({ q: 'miles', style: 'Jazz', sort: 'PRICE_ASC' });
  expect(control('Clear search and filters').getAttribute('href')).toBe('/');
  closePage(api);

  await openForm({ sort: 'PRICE_ASC' });
  expect(control('Clear search and filters').getAttribute('href')).toBe('/');
});

it('offers to clear the filters only when there are any', async () => {
  await openForm({});
  await optionsArrive();
  expect(mainText()).not.toContain('Clear search and filters');
  closePage(api);

  await openForm({ style: 'Jazz' });
  await optionsArrive();
  expect(control('Clear search and filters').getAttribute('href')).toBe('/');
});

// Edge case: Back restores the page from memory with what was typed just before leaving
// it, next to results made with the filters of the address.
it('puts back the filters of the address when the page is restored from memory', async () => {
  await openForm({ yearFrom: 1959, style: 'Jazz' });
  await optionsArrive();
  field('Year from').value = 'abc';
  field('Style').value = 'Rock';
  click('Apply');
  expect(announced('alert')).toHaveLength(1);

  showAgain(true);

  expect(field('Year from').value).toBe('1959');
  expect(field('Style').value).toBe('Jazz');
  expect(announced('alert')).toEqual([]);
});

it.each([
  { filters: { sort: 'PRICE_ASC' } as const, shown: 'Price: low to high' },
  { filters: {}, shown: 'Default order' },
])('puts back "$shown" when the page is restored from memory', async ({ filters, shown }) => {
  await openForm(filters);
  field('Sort by').value = 'YEAR_DESC';

  showAgain(true);

  expect(shownOrder()).toBe(shown);
});

// Edge case: when Back loads the page again instead of restoring it from memory, the
// browser puts back the value chosen just before leaving, next to the results of the
// address. `autocomplete="off"` tells it not to. This only checks that every control asks
// for it; what the browser then does is in e2e/tests/filters.spec.ts. The controls are read
// from the form, so a new one without the attribute fails too. jsdom has no `autocomplete`
// on a select: it is `undefined` until the form sets it. `toEqual` would ignore a new select
// with that value, so the comparison is strict.
it('tells the browser not to put back the old value of any control on Back', async () => {
  await openForm({});

  const controls = document.querySelectorAll<HTMLInputElement | HTMLSelectElement>('input, select');
  const autocomplete = Object.fromEntries(
    [...controls].map((each) => [each.labels?.[0]?.textContent ?? each.name, each.autocomplete]),
  );

  expect(autocomplete).toStrictEqual({
    'Search artist or title': 'off',
    'Year from': 'off',
    'Year to': 'off',
    Label: 'off',
    Style: 'off',
    Format: 'off',
    'Sort by': 'off',
  });
});
