import type { Locator, Page } from '@playwright/test';
import { Header } from './header.ts';

/** The detail page of one record (`/record.html?id=42`). */
export class RecordPage {
  readonly header: Header;
  /** Everything about the record. */
  readonly content: Locator;
  readonly title: Locator;
  readonly price: Locator;
  /** Year, label, style, format and availability, in this order. */
  readonly fields: Locator;
  readonly addToCart: Locator;
  /** "Loading record…" at first, then what happened after the last "Add to cart". */
  readonly status: Locator;
  private readonly page: Page;

  constructor(page: Page) {
    this.page = page;
    this.header = new Header(page);
    const main = page.getByRole('main');
    this.content = main;
    this.title = main.getByRole('heading', { level: 1 });
    this.price = main.getByTestId('record-price');
    this.fields = main.getByRole('definition');
    this.addToCart = main.getByRole('button', { name: 'Add to cart' });
    this.status = main.getByRole('status');
  }

  async goto(recordId: number): Promise<void> {
    await this.page.goto(`/record.html?id=${String(recordId)}`);
  }
}
