import type { Locator, Page } from '@playwright/test';
import { Header } from './header.ts';

/** What the filter form can be asked for; anything left out keeps its current value. */
export interface Filters {
  yearFrom?: string;
  yearTo?: string;
  label?: string;
  style?: string;
  format?: string;
  /** The order, by the text the shopper reads: "Price: low to high". */
  sort?: string;
}

/**
 * The catalogue (`/`): the search and filter form, and the records it found.
 *
 * Page objects hold selectors and actions, never assertions: they expose locators
 * and the tests say what to expect of them, so a failure points at the test.
 */
export class CataloguePage {
  readonly header: Header;
  /** The title of the page, above the form. */
  readonly heading: Locator;
  /** Titles of the records on this page, in order. */
  readonly recordTitles: Locator;
  /** The cards of the records on this page, in order. */
  readonly cards: Locator;
  /** The section with the results or the message shown instead of them. */
  readonly results: Locator;
  /** Shown with the error when the records could not be loaded. */
  readonly tryAgain: Locator;
  /** The three selects. Until the facets arrive they offer only the active filter. */
  readonly label: Locator;
  readonly style: Locator;
  readonly format: Locator;
  /** The order of the results. Its options do not wait for the facets. */
  readonly sort: Locator;
  /** Below the results: "Page 2 of 4" and the links to the pages around it. */
  readonly pagination: Locator;
  readonly nextPage: Locator;
  private readonly page: Page;
  private readonly form: Locator;

  constructor(page: Page) {
    this.page = page;
    this.header = new Header(page);
    this.heading = page.getByRole('heading', { level: 1, name: 'Catalogue' });
    this.form = page.getByRole('search', { name: 'Catalogue' });
    this.results = page.getByRole('region', { name: 'Catalogue' });
    this.recordTitles = this.results.getByRole('heading', { level: 2 });
    this.cards = this.results.getByRole('listitem');
    this.tryAgain = this.results.getByRole('button', { name: 'Try again' });
    this.pagination = this.results.getByRole('navigation', { name: 'Pagination' });
    this.nextPage = this.pagination.getByRole('link', { name: 'Next page' });
    this.label = this.form.getByRole('combobox', { name: 'Label' });
    this.style = this.form.getByRole('combobox', { name: 'Style' });
    this.format = this.form.getByRole('combobox', { name: 'Format' });
    this.sort = this.form.getByRole('combobox', { name: 'Sort by' });
  }

  /** Opens a page of the catalogue, counted from 1 as people see it. */
  async goto(pageNumber = 1): Promise<void> {
    await this.page.goto(pageNumber === 1 ? '/' : `/?page=${String(pageNumber)}`);
  }

  /** Searches artist or title, keeping the filters of the form. */
  async search(text: string): Promise<void> {
    await this.form.getByRole('searchbox', { name: 'Search artist or title' }).fill(text);
    await this.apply();
  }

  /**
   * Applies filters and the order, keeping the search. Selecting waits until the option
   * has arrived.
   */
  async filterBy({ yearFrom, yearTo, label, style, format, sort }: Filters): Promise<void> {
    const years = { 'Year from': yearFrom, 'Year to': yearTo };
    for (const [name, value] of Object.entries(years)) {
      if (value !== undefined) await this.form.getByRole('textbox', { name }).fill(value);
    }
    if (label !== undefined) await this.label.selectOption(label);
    if (style !== undefined) await this.style.selectOption(style);
    if (format !== undefined) await this.format.selectOption(format);
    if (sort !== undefined) await this.sort.selectOption({ label: sort });
    await this.apply();
  }

  /** The card of the record with exactly this title. */
  record(title: string): RecordCard {
    return new RecordCard(this.page, this.results, title);
  }

  /**
   * Loads a new page. The tests' next assertion on the results waits for it, so
   * it must expect something the previous results did not show.
   */
  private async apply(): Promise<void> {
    await this.form.getByRole('button', { name: 'Apply' }).click();
  }
}

/** One record in the catalogue list. */
export class RecordCard {
  readonly link: Locator;
  readonly price: Locator;
  readonly addToCart: Locator;
  /** What happened after the last "Add to cart". */
  readonly status: Locator;

  constructor(page: Page, results: Locator, title: string) {
    // `exact`: "Closer" must not also match a longer title that contains it.
    // From the page, not from the section: `filter` looks for it inside each list item.
    const link = page.getByRole('link', { name: title, exact: true });
    const card = results.getByRole('listitem').filter({ has: link });
    this.link = card.getByRole('link', { name: title, exact: true });
    this.price = card.getByTestId('record-price');
    this.addToCart = card.getByRole('button', { name: 'Add to cart' });
    this.status = card.getByRole('status');
  }
}
