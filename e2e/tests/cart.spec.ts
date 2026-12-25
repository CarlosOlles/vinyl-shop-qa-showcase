/**
 * The cart across pages, reloads and Back.
 *
 * - Layer: UI E2E, `@regression` (nightly).
 * - Risk covered: the shopper sees a cart that is not the real one: lost on a reload,
 *   out of date after Back or after leaving a page while a change is being saved, a
 *   record on two lines, or a change lost without a word. Or asks for more copies than
 *   the stock and is not told why the cart did not change. Or a discount code does not
 *   follow the cart. Or, on a phone, cannot tell
 *   which field a label belongs to.
 * - Why this layer: it needs a real localStorage, page loads, browser cache, DOM and
 *   layout, and only a browser delivers a request whose page is gone. The cart's rules
 *   are tested lower down (cart-store.test.ts and the app's tests).
 * - Real: everything (packaged frontend, API, PostgreSQL). Mocked: nothing, except in
 *   two tests: one request is made to fail in one, and to arrive late in the other.
 * - Data: the catalogue seed (V3__seed_catalogue.sql), which no test modifies; each
 *   test has its own cart. Totals are written out, not computed, so a test cannot
 *   repeat the shop's mistake.
 */
import { expect, test } from '../fixtures/index.ts';
import type { CartLine } from '../pages/cart-page.ts';

/** The most space, in pixels, between a label and its field for them to look related. */
const MAX_LABEL_GAP = 24;

/**
 * 'together' when the quantity label is just to the left of its field or just above it.
 * Otherwise, where the two are, so that the failure shows it.
 */
async function quantityLabelPosition(line: CartLine): Promise<string> {
  const label = await line.quantityLabel.boundingBox();
  const field = await line.quantity.boundingBox();
  if (label === null || field === null) {
    return `not shown: ${label === null ? 'label' : 'field'}`;
  }
  const labelRight = label.x + label.width;
  const labelBottom = label.y + label.height;
  const fieldRight = field.x + field.width;
  const fieldBottom = field.y + field.height;
  // Rounded: the browser places boxes at fractions of a pixel.
  const isGapSmall = (gap: number): boolean =>
    Math.round(gap) >= 0 && Math.round(gap) <= MAX_LABEL_GAP;

  const sameRow = label.y < fieldBottom && field.y < labelBottom;
  const sameColumn = label.x < fieldRight && field.x < labelRight;
  const beside = sameRow && isGapSmall(field.x - labelRight);
  const above = sameColumn && isGapSmall(field.y - labelBottom);
  if (beside || above) {
    return 'together';
  }
  const range = (from: number, to: number): string =>
    `${String(Math.round(from))}-${String(Math.round(to))}`;
  return (
    `apart: label x ${range(label.x, labelRight)}, y ${range(label.y, labelBottom)}; ` +
    `field x ${range(field.x, fieldRight)}, y ${range(field.y, fieldBottom)}`
  );
}

// Issue #12, scenario "Adding a record already in the cart increments its quantity".
// Edge case: the cart comes from an earlier visit, so the page must add to it and not
// start a new one.
test(
  'adding a record that is already in the cart increases its quantity',
  { tag: '@regression' },
  async ({ seedCart, cataloguePage, cartPage }) => {
    await seedCart([{ title: 'Kind of Blue', quantity: 1 }]);
    await cataloguePage.goto();

    const kindOfBlue = cataloguePage.record('Kind of Blue');
    await kindOfBlue.addToCart.click();
    await expect(kindOfBlue.status).toHaveText('Added. Copies in your cart: 2.');

    await cataloguePage.header.cartLink.click();
    // One title: a second line for the same record would add another.
    await expect(cartPage.recordTitles).toHaveText(['Kind of Blue']);
    await expect(cartPage.line('Kind of Blue').quantity).toHaveValue('2');
    // 2 x 24.90
    await expect(cartPage.total).toHaveText('€49.80');
  },
);

// Issue #12, scenario "Cart survives a reload and navigation". Edge case: the cart is
// created by the page itself, not by `seedCart`, so its id is remembered only if the
// shop stored it. Two records and a changed quantity, because with one copy of one record
// a cart that lost a line or a change would look right.
test(
  'the cart survives a reload and moving between pages',
  { tag: '@regression' },
  async ({ page, cataloguePage, recordPage, cartPage }) => {
    await cataloguePage.goto();
    const blueTrain = cataloguePage.record('Blue Train');
    await blueTrain.addToCart.click();
    await expect(blueTrain.status).toHaveText('Added. Copies in your cart: 1.');

    await page.reload();
    await expect(cataloguePage.header.cartLink).toHaveText('Cart (1)');

    const kindOfBlue = cataloguePage.record('Kind of Blue');
    await kindOfBlue.addToCart.click();
    await expect(kindOfBlue.status).toHaveText('Added. Copies in your cart: 1.');

    await blueTrain.link.click();
    await expect(recordPage.title).toHaveText('Blue Train');
    await expect(recordPage.header.cartLink).toHaveText('Cart (2)');

    await recordPage.header.cartLink.click();
    await expect(cartPage.recordTitles).toHaveText(['Blue Train', 'Kind of Blue']);
    await cartPage.line('Kind of Blue').setQuantity(3);
    // 29.90 + 3 x 24.90. The new total comes with the API's answer, so the change is
    // saved before the reload.
    await expect(cartPage.total).toHaveText('€104.60');

    await page.reload();
    await expect(cartPage.recordTitles).toHaveText(['Blue Train', 'Kind of Blue']);
    await expect(cartPage.line('Blue Train').quantity).toHaveValue('1');
    await expect(cartPage.line('Kind of Blue').quantity).toHaveValue('3');
    await expect(cartPage.total).toHaveText('€104.60');
    await expect(cartPage.header.cartLink).toHaveText('Cart (4)');
  },
);

// Issue #12, scenario "Cart survives a reload and navigation", for the reload that Back
// does. Edge case (bug found at checkpoint C4, Task 45): the browser may answer the
// reloaded page from its cache, with the cart from before the last change. The API
// prevents it with `Cache-Control: no-store`, tested in CartControllerTest.
// No `page.route` in these two tests: it switches the browser's cache off
// (https://playwright.dev/docs/api/class-page#page-route), and the bug with it.
test(
  'going back to the cart after a change shows the current cart',
  { tag: '@regression' },
  async ({ seedCart, cartPage, recordPage, goBackWithReload }) => {
    await seedCart([
      { title: 'Kind of Blue', quantity: 1 },
      { title: 'Bitches Brew', quantity: 3 },
    ]);
    await cartPage.goto();
    await expect(cartPage.total).toHaveText('€120.90');

    await cartPage.line('Kind of Blue').link.click();
    await expect(recordPage.title).toHaveText('Kind of Blue');
    await recordPage.addToCart.click();
    await expect(recordPage.status).toHaveText('Added. Copies in your cart: 2.');
    await goBackWithReload();

    await expect(cartPage.line('Kind of Blue').quantity).toHaveValue('2');
    // 2 x 24.90 + 3 x 32.00
    await expect(cartPage.total).toHaveText('€145.80');
    await expect(cartPage.header.cartLink).toHaveText('Cart (5)');
  },
);

// Same edge case on the catalogue, where only the header shows the cart.
test(
  'going back to the catalogue after a cart change shows the current count',
  { tag: '@regression' },
  async ({ seedCart, cataloguePage, recordPage, goBackWithReload }) => {
    await seedCart([{ title: 'Kind of Blue', quantity: 1 }]);
    await cataloguePage.goto();
    await expect(cataloguePage.header.cartLink).toHaveText('Cart (1)');

    await cataloguePage.record('Kind of Blue').link.click();
    await expect(recordPage.title).toHaveText('Kind of Blue');
    await recordPage.addToCart.click();
    await expect(recordPage.status).toHaveText('Added. Copies in your cart: 2.');
    await goBackWithReload();

    await expect(cataloguePage.header.cartLink).toHaveText('Cart (2)');
  },
);

// Issue #12, scenario "Change the quantity". Edge case (found in the review of Task 27):
// two changes overlap, the first fails and the second succeeds. The success message of
// the second replaced the error, so the shopper never learnt that the first was lost.
// The connection failure is simulated: the running shop cannot be made to fail for one
// request only.
test(
  'the error of a failed change stays when a later change succeeds',
  { tag: '@regression' },
  async ({ page, seedCart, cartPage }) => {
    await seedCart([
      { title: 'Blue Train', quantity: 1 },
      { title: 'Kid A', quantity: 1 },
    ]);
    let failFirstChange = (): void => undefined;
    const secondChangeMade = new Promise<void>((resolve) => {
      failFirstChange = resolve;
    });
    // Only the first change, held until the second is made, so the two always overlap.
    await page.route(
      '**/api/carts/*/items/*',
      async (route) => {
        await secondChangeMade;
        await route.abort();
      },
      { times: 1 },
    );
    await cartPage.goto();

    await cartPage.line('Blue Train').setQuantity(5);
    await cartPage.line('Kid A').setQuantity(2);
    failFirstChange();

    // The amounts of the second change first: its message would come with them.
    await expect(cartPage.line('Kid A').total).toHaveText('€59.00');
    await expect(cartPage.status).toHaveText(
      'The connection failed during a change. The cart below is the one saved in the shop now. If it is not right, change it again.',
    );
    await expect(cartPage.line('Blue Train').quantity).toHaveValue('1');
    // 29.90 + 2 x 29.50
    await expect(cartPage.total).toHaveText('€88.90');
  },
);

// Issue #132, scenario "The page after a refused change". Edge case: 13 is one more than the
// 12 copies in the seed. The only case of this in a browser: it proves that the packaged
// page, the API and the real stock work together. The variants are in cart.dom.test.ts,
// cart-store.test.ts and CartTest.
test(
  'a quantity above the stock is refused with the reason, and the cart stays as it was',
  { tag: '@regression' },
  async ({ seedCart, cartPage }) => {
    await seedCart([{ title: 'Kind of Blue', quantity: 1 }]);
    await cartPage.goto();

    await cartPage.line('Kind of Blue').setQuantity(13);

    // The message first: the page shows it after the cart, so what follows is the final state.
    await expect(cartPage.line('Kind of Blue').quantityError).toHaveText(
      'Only 12 copies of "Kind of Blue" are in stock.',
    );
    await expect(cartPage.line('Kind of Blue').quantity).toHaveValue('1');
    await expect(cartPage.total).toHaveText('€24.90');
    await expect(cartPage.header.cartLink).toHaveText('Cart (1)');
  },
);

// Issue #133, scenarios "The discount follows the cart" and "The cart page". The only case of
// discount codes in a browser: Enter sends the form, and the packaged page, the API and the
// code in the database agree. The rules are in CartTest and DiscountCodeTest, and the messages
// and refused codes in cart.dom.test.ts.
test(
  'a discount code follows a change of quantity and is still there after a reload',
  { tag: '@regression' },
  async ({ page, seedCart, cartPage }) => {
    await seedCart([{ title: 'Kind of Blue', quantity: 1 }]);
    await cartPage.goto();

    // VINYL10 takes 10% off and never expires (V5__create_discount_code.sql).
    await cartPage.applyCode('vinyl10');
    await expect(cartPage.status).toHaveText(
      'Discount code VINYL10 is applied. Discount: €2.49. Cart total: €22.41.',
    );

    await cartPage.line('Kind of Blue').setQuantity(2);
    // 2 x 24.90, and 10% of it
    await expect(cartPage.subtotal).toHaveText('€49.80');
    await expect(cartPage.discount).toHaveText('−€4.98');
    await expect(cartPage.total).toHaveText('€44.82');

    await page.reload();
    await expect(cartPage.removeCodeButton('VINYL10')).toBeVisible();
    await expect(cartPage.subtotal).toHaveText('€49.80');
    await expect(cartPage.discount).toHaveText('−€4.98');
    await expect(cartPage.total).toHaveText('€44.82');
  },
);

// Issue #12, scenario "Change the quantity". Edge case (found by exploring, Task 68): the
// shopper types a quantity and clicks a link at once. The field reports its change only
// when the click takes the focus from it, so the change is sent while the page is closing.
// Only a real browser orders those events and decides what happens to the request.
test(
  'a quantity typed just before clicking a link is saved',
  { tag: '@regression' },
  async ({ page, seedCart, cartPage }) => {
    await seedCart([{ title: 'Kind of Blue', quantity: 1 }]);
    await cartPage.goto();

    // Not `setQuantity`: it leaves the field, and here only the click may do that.
    await cartPage.line('Kind of Blue').quantity.fill('4');
    await cartPage.header.catalogueLink.click();
    // The cart page has the same header: only the address tells that it was left.
    await expect(page).toHaveURL('/');

    // The shop may still be saving, and then the page waits for it (the test after this one).
    await cartPage.goto();
    await expect(cartPage.line('Kind of Blue').quantity).toHaveValue('4');
    // 4 x 24.90
    await expect(cartPage.total).toHaveText('€99.60');
  },
);

// Issue #12, scenario "Cart survives a reload and navigation". Edge case (found while testing
// Task 68, Task 75): the change is still on its way when the next page reads the cart, so that
// page gets the old one. The change is held until then, so the order is always the bad one.
// Only a real browser delivers a request whose page is gone.
test(
  'the next page counts a change that was still being saved when the shopper left',
  { tag: '@regression' },
  async ({ page, seedCart, cartPage, cataloguePage }) => {
    await seedCart([{ title: 'Kind of Blue', quantity: 1 }]);
    let releaseChange = (): void => undefined;
    const oldCartRead = new Promise<void>((resolve) => {
      releaseChange = resolve;
    });
    await page.route(
      '**/api/carts/*/items/*',
      async (route) => {
        await oldCartRead;
        await route.continue();
      },
      { times: 1 },
    );
    await cartPage.goto();
    // The cart page has read the cart, so the next read is the one of the next page.
    await expect(cartPage.line('Kind of Blue').quantity).toHaveValue('1');
    const nextPageRead = page.waitForResponse(
      (response) =>
        response.request().method() === 'GET' && /\/api\/carts\/[^/]+$/.test(response.url()),
    );

    await cartPage.line('Kind of Blue').quantity.fill('4');
    await cartPage.header.catalogueLink.click();
    const oldCart = (await (await nextPageRead).json()) as { items: { quantity: number }[] };
    expect(oldCart.items.map((item) => item.quantity)).toEqual([1]);
    releaseChange();

    await expect(cataloguePage.header.cartLink).toHaveText('Cart (4)');
    await expect(page).toHaveURL('/');
  },
);

// Task 69 (found by exploring). Edge case: a phone, where the parts of a line do not fit in
// one row. The label stayed at the right end of one row and its field started the next, so
// they did not look related. The accessible name was right all the time: only the layout
// shows it.
test(
  'on a phone, the quantity label of every line is next to its field',
  { tag: '@regression' },
  async ({ page, seedCart, cartPage }) => {
    await page.setViewportSize({ width: 375, height: 800 });
    await seedCart([
      { title: 'Kind of Blue', quantity: 1 },
      { title: 'Brilliant Corners', quantity: 2 },
    ]);
    await cartPage.goto();
    await expect(cartPage.recordTitles).toHaveText(['Kind of Blue', 'Brilliant Corners']);

    const kindOfBlue = cartPage.line('Kind of Blue');
    const brilliantCorners = cartPage.line('Brilliant Corners');
    await expect(kindOfBlue.quantityLabel).toBeVisible();
    await expect(brilliantCorners.quantityLabel).toBeVisible();
    // Both lines in one assertion, so that a failure shows the positions of both.
    await expect
      .poll(async () => ({
        'Kind of Blue': await quantityLabelPosition(kindOfBlue),
        'Brilliant Corners': await quantityLabelPosition(brilliantCorners),
      }))
      .toEqual({ 'Kind of Blue': 'together', 'Brilliant Corners': 'together' });
  },
);
