import type { Locator, Page } from '@playwright/test';
import { Header } from './header.ts';

/** The cart (`/cart.html`): its lines, the discount code and the amounts. */
export class CartPage {
  readonly header: Header;
  /** Titles of the records in the cart, in the order they were added. */
  readonly recordTitles: Locator;
  readonly subtotal: Locator;
  readonly discount: Locator;
  readonly total: Locator;
  readonly codeField: Locator;
  /** The lines, the code and the amounts, or the message shown instead of them. */
  readonly content: Locator;
  /** What happened after the last change: the new state of the cart or an error. */
  readonly status: Locator;
  private readonly page: Page;

  constructor(page: Page) {
    this.page = page;
    this.header = new Header(page);
    this.content = page.getByRole('region', { name: 'Cart' });
    this.recordTitles = this.content.getByRole('heading', { level: 2 });
    this.subtotal = this.content.getByTestId('cart-subtotal');
    this.discount = this.content.getByTestId('cart-discount');
    this.total = this.content.getByTestId('cart-total');
    this.codeField = this.content.getByRole('textbox', { name: 'Discount code' });
    this.status = page.getByRole('main').getByRole('status');
  }

  async goto(): Promise<void> {
    await this.page.goto('/cart.html');
  }

  /** Types a discount code and sends it with Enter, as most shoppers do. */
  async applyCode(code: string): Promise<void> {
    await this.codeField.fill(code);
    await this.codeField.press('Enter');
  }

  /** The button that removes this code. It is there only while the cart has the code. */
  removeCodeButton(code: string): Locator {
    return this.content.getByRole('button', { name: `Remove discount code ${code}` });
  }

  /** The line of the record with exactly this title. */
  line(title: string): CartLine {
    return new CartLine(this.page, this.content, title);
  }
}

/** One record in the cart. */
export class CartLine {
  readonly link: Locator;
  readonly quantity: Locator;
  /** The visible text that names the field, found by that text and not through the field. */
  readonly quantityLabel: Locator;
  readonly total: Locator;
  readonly removeButton: Locator;
  /** Why the quantity was not accepted, by the page or by the shop. */
  readonly quantityError: Locator;

  constructor(page: Page, content: Locator, title: string) {
    // `exact`: "Closer" must not also match a longer title that contains it.
    // From the page, not from the section: `filter` looks for it inside each list item.
    const link = page.getByRole('link', { name: title, exact: true });
    const line = content.getByRole('listitem').filter({ has: link });
    this.link = line.getByRole('link', { name: title, exact: true });
    this.quantity = line.getByRole('spinbutton', { name: 'Quantity' });
    // Only the start: the title that follows it is for screen readers.
    this.quantityLabel = line.getByText(/^Quantity\b/);
    this.total = line.getByTestId('line-total');
    this.removeButton = line.getByRole('button', { name: 'Remove' });
    this.quantityError = line.getByRole('alert');
  }

  /** Types a quantity and leaves the field: the page saves it on `change`, not on every key. */
  async setQuantity(quantity: number): Promise<void> {
    await this.quantity.fill(String(quantity));
    await this.quantity.blur();
  }
}
