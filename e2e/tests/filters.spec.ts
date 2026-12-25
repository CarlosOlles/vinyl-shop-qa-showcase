/**
 * Filter form of the catalogue.
 *
 * - Layer: UI E2E, `@regression` (nightly).
 * - Risk covered: the form and the results disagree. A filter is not sent, an empty
 *   result looks like a broken page, a reload loses the filters or the page of the
 *   results, or the controls stop showing the filters that apply and the next Apply
 *   silently drops them. The same for the order: after Back, "Sort by" names an order
 *   that is not the one of the records.
 * - Why this layer: only a real browser opens the address the form builds and puts form
 *   values back on Back. The form's own behaviour is unit tested with an emulated DOM
 *   (filters.dom.test.ts), which does not navigate, and the filter queries against
 *   PostgreSQL in the app's integration tests (Task 19). Here the form, the address and
 *   the real results are checked together.
 * - Real: everything (packaged frontend, API, PostgreSQL). Mocked: nothing.
 * - Data: the catalogue seed (V3__seed_catalogue.sql), which no test modifies.
 */
import { expect, test } from '../fixtures/index.ts';

// Issue #10, scenario "Combined filters with no results". Edge case: Blue Note and
// Rock both have records, but none in common, so the list is empty only if the two
// filters are combined.
test(
  'combined filters that no record matches show the empty state',
  { tag: '@regression' },
  async ({ cataloguePage }) => {
    await cataloguePage.goto();

    await cataloguePage.filterBy({ label: 'Blue Note', style: 'Rock' });

    await expect(cataloguePage.results).toContainText('No records match your search and filters.');
    await expect(cataloguePage.recordTitles).toHaveCount(0);
  },
);

// Issue #10, scenario "Year range includes both bounds". Edge case: two consecutive
// years, so every record found is on a bound (five from 1979 and four from 1980). The
// seed also has records before and after, which would appear if a bound were not sent.
test(
  'a year range includes the records of both bounds',
  { tag: '@regression' },
  async ({ cataloguePage }) => {
    await cataloguePage.goto();

    await cataloguePage.filterBy({ yearFrom: '1979', yearTo: '1980' });

    await expect(cataloguePage.recordTitles).toHaveText([
      'American Garage',
      'La leyenda del tiempo',
      'Back in Black',
      'Highway to Hell',
      'London Calling',
      'Closer',
      'Love Will Tear Us Apart',
      'Remain in Light',
      'Off the Wall',
    ]);
  },
);

// Issue #10, scenario "Filters in the address survive a reload". Edge case: page 2 of the
// results, so the reload has to keep the filters and the page together. The seed has 22
// jazz LPs, 20 to a page.
test(
  'reloading page 2 of filtered results keeps the filters and the page',
  { tag: '@regression' },
  async ({ page, cataloguePage }) => {
    await cataloguePage.goto();
    await cataloguePage.filterBy({ style: 'Jazz', format: 'LP' });
    await expect(cataloguePage.pagination).toContainText('Page 1 of 2');
    await cataloguePage.nextPage.click();
    await expect(cataloguePage.recordTitles).toHaveText([
      'Saxophone Colossus',
      'Song for My Father',
    ]);

    await page.reload();

    await expect(page).toHaveURL('/?style=Jazz&format=LP&page=2');
    await expect(cataloguePage.recordTitles).toHaveText([
      'Saxophone Colossus',
      'Song for My Father',
    ]);
    // The facets have arrived: before that the selects offer only the active filter.
    await expect(cataloguePage.style).toContainText('Rock');
    await expect(cataloguePage.style).toHaveValue('Jazz');
    await expect(cataloguePage.format).toHaveValue('LP');
  },
);

// Issue #10, scenario "Filters in the address survive a reload", for the reload that
// Back does. Edge case (bug found in the review of Task 26): the browser puts back the
// value each select had when the page was left, here the filters of the next search.
// That value is not an option until the facets arrive, so the select ended up on "Any"
// while its filter still applied, and the next Apply dropped it. All three selects
// change before leaving, because an unchanged one would hide the bug.
test(
  'going back keeps the filters in the form and in the next Apply',
  { tag: '@regression' },
  async ({ page, cataloguePage, goBackWithReload }) => {
    const columbiaJazz = [
      'Kind of Blue',
      'Bitches Brew',
      'Head Hunters',
      'Mingus Ah Um',
      'Time Out',
      'Heavy Weather',
    ];

    await test.step('filter, then filter by something else', async () => {
      await cataloguePage.goto();
      await cataloguePage.filterBy({ label: 'Columbia', style: 'Jazz', format: 'LP' });
      await expect(cataloguePage.recordTitles).toHaveText(columbiaJazz);
      await cataloguePage.filterBy({ label: 'Factory', style: 'Rock', format: 'SINGLE' });
      await expect(cataloguePage.recordTitles).toHaveText(['Love Will Tear Us Apart']);
    });

    await test.step('go back: the address, the results and the selects have the first filters', async () => {
      await goBackWithReload();
      await expect(page).toHaveURL('/?label=Columbia&style=Jazz&format=LP');
      await expect(cataloguePage.recordTitles).toHaveText(columbiaJazz);
      // The facets have arrived: before that the selects offer only the active filter.
      await expect(cataloguePage.label).toContainText('Factory');
      await expect(cataloguePage.label).toHaveValue('Columbia');
      await expect(cataloguePage.style).toHaveValue('Jazz');
      await expect(cataloguePage.format).toHaveValue('LP');
    });

    await test.step('apply one more filter: the first ones still apply', async () => {
      await cataloguePage.filterBy({ yearFrom: '1960' });
      await expect(cataloguePage.recordTitles).toHaveText([
        'Bitches Brew',
        'Head Hunters',
        'Heavy Weather',
      ]);
    });
  },
);

// Issue #131, scenario "Going back". Edge case: the browser puts back the order chosen
// just before leaving. Unlike the filters above, that order is an option from the start,
// so the control would show it next to records in another order. Both searches find the
// same six records, so only their order can tell which one applies.
test(
  'going back keeps the order in the records and in the control',
  { tag: '@regression' },
  async ({ page, cataloguePage, goBackWithReload }) => {
    const cheapestFirst = [
      'Time Out',
      'Heavy Weather',
      'Mingus Ah Um',
      'Head Hunters',
      'Kind of Blue',
      'Bitches Brew',
    ];

    await test.step('filter and sort by price, then sort by year', async () => {
      await cataloguePage.goto();
      await cataloguePage.filterBy({
        label: 'Columbia',
        style: 'Jazz',
        format: 'LP',
        sort: 'Price: low to high',
      });
      await expect(cataloguePage.recordTitles).toHaveText(cheapestFirst);
      await cataloguePage.filterBy({ sort: 'Year: new to old' });
      await expect(cataloguePage.recordTitles).toHaveText([
        'Heavy Weather',
        'Head Hunters',
        'Bitches Brew',
        'Kind of Blue',
        'Mingus Ah Um',
        'Time Out',
      ]);
    });

    await test.step('go back: the address, the records and the control have the first order', async () => {
      await goBackWithReload();
      await expect(page).toHaveURL('/?label=Columbia&style=Jazz&format=LP&sort=PRICE_ASC');
      await expect(cataloguePage.recordTitles).toHaveText(cheapestFirst);
      await expect(cataloguePage.sort).toHaveValue('PRICE_ASC');
      // The text too: it is what the shopper reads.
      await expect(cataloguePage.sort.getByRole('option', { selected: true })).toHaveText(
        'Price: low to high',
      );
    });
  },
);
