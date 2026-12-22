import type { Locator, Page } from '@playwright/test';

/** The header every page of the shop shows. */
export class Header {
  readonly catalogueLink: Locator;
  /** Its text carries the number of copies in the cart: `Cart (2)`. */
  readonly cartLink: Locator;

  constructor(page: Page) {
    const nav = page.getByRole('navigation', { name: 'Main' });
    this.catalogueLink = nav.getByRole('link', { name: 'Catalogue' });
    this.cartLink = nav.getByRole('link', { name: 'Cart' });
  }
}
