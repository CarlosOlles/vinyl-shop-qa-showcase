# Task 84: Show the stock limit in the shop

**Priority:** MEDIUM

[tag:phase-4] [tag:frontend] [tag:contract] [tag:M]

**Issue:** #132

**Description:** The pages tell the shopper about the limit: a sold out record cannot be added, and asking for too many copies shows why it was refused.

**Acceptance criteria:**
- [x] On the catalogue and the record page, a record with stock 0 says "Sold out" and has no button to add it.
- [x] When the shop refuses a quantity or an add, the page shows the message of the API, and the quantity, the total and the count in the header are the ones of the server.
- [x] The next page does not wait for a refused change (Task 75).
- [x] The pact has the refused change, and `frontend/pacts/` is regenerated.
- [x] A UI E2E test asks for more copies than the stock and sees the error (plan, section 4).

**Verification:**
- [x] `npm --prefix frontend test`, `run lint` and `run typecheck` pass.
- [x] `./gradlew contractTest` passes and leaves no difference.
- [x] Every Playwright test passes against the stack.
- [x] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 83

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/components/add-to-cart.ts`, `frontend/src/pages/cart.ts` and their tests
- `frontend/src/api/cart.pact.test.ts`, `frontend/pacts/`
- `e2e/tests/cart.spec.ts`
- `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- The API still decides: the page can be older than the stock.

## Handoff (2026-12-25, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/140

**Done**
- **Sold out:** a catalogue card and the record page of a record with stock 0 have no "Add to cart" button. Both already said "Sold out".
- **Refused change or add:** after a 409 the cart store reads the cart again, so the quantity, the total and the count in the header are the real ones, also when another tab changed the cart. If that read fails, the message of the shop is still shown, with the last cart known.
- **The next page:** the note of Task 75 is removed as soon as the refusal arrives, before the cart is read. If the page is gone before that, nobody removes the note. So the next page also looks at the stock of the record, and stops waiting when the change asks for more. Without this it waited the full 5 seconds.
- **Pact:** the refused `PUT` (4 copies with 3 in stock) and the refused `POST` (a sold out record), with one new provider state.
- `docs/traceability.md`: the three scenarios of the pages, the summary row, and the sentences about Task 84. The header of `add-to-cart.ts` no longer says that sold out records can be added.

**Decisions**
- A refused quantity is explained in its line, next to the field, and not in the notice above the list. In Chromium, with four lines and 320 or 375 pixels, the notice was off the screen: the quantity went back to 1 and nothing said why. The field gets `aria-describedby` but not `aria-invalid`, because it shows the real quantity again. If the line is gone, the message goes to the notice.
- When a page is older than the stock, its button stays after "… is sold out." until the next load. The story does not ask for more.
- `.cart-line .quantity` can wrap now: with the text at 200%, the cart was 386 pixels wide on screens of 320 and 375.

**Existing tests that changed**

| Test | Change | Reason |
|---|---|---|
| `catalogue.dom.test.ts`, `asks for the page and the filters of the address and shows the records` | The sold out card has no button and no status line | New requirement |
| `catalogue.dom.test.ts`, `adds the record of the card that was clicked` | Its record has 1 copy instead of 0 | A sold out record has no button. The checks are the same |
| `record-detail.test.ts`, `shows every field of the record named in the query string` | Expects `soldOut: false` too | The view has a new member |
| `record-detail.test.ts`, `shows a record with no stock as sold out` | Also checks `soldOut: true` | One check more |

**Tests**
- `npm --prefix frontend test`: 258 of 258; with `-- --coverage`, 97% of lines. Lint and type check pass in `frontend` and `e2e`.
- `npm --prefix frontend run test:pact`: 17 of 17. `./gradlew contractTest` passes and does not change the regenerated pact.
- `npm --prefix e2e test` against the stack built from this branch: 23 of 23.
- `traceability-check.mjs` passes. `./gradlew build` was not run locally; `pr-gate` runs it in parts.
- Seen failing first: 6 tests of the store, 5 of the two record pages, and the one that wants the message in the line. The refused add in `add-to-cart.dom.test.ts` and the message for a line that is gone passed when written, so the code was broken on purpose instead: five breaks in the store, the record page and the cart page each made at least one test fail.
- In Chromium at 320, 375 and 1280 pixels, with normal text and at 200%: a refused add, a sold out record and a refused quantity in the fourth line. Nothing is wider than the screen now, and the message is visible next to the field, which keeps the focus.

**Limits**
- If the shopper leaves before the refusal arrives, the next page shows the real cart but not the reason.
- The other errors of a change (no connection, 500) are still only in the notice, which can be off the screen on a phone. It was like that before.
- In a row of the catalogue, the price of a sold out card is lower than the others, because cards align at the bottom.
- `docs/images/shop-search.png`, in the README, still shows the button on a sold out record, and `shop-catalogue.png` is older than the sort control. They are shared files, so they were not changed.

**Skills used**
- `test-driven-development`: tests of the store and the pages written before their code, and seen failing as listed above.
- `incremental-implementation`: store, then pages, then pact, then the message in the line, with the unit tests after each.
- `story-to-test-cases`: 13 cases for the three scenarios. All are covered; the variant from the catalogue card (132-06) only through the shared button.
- `write-tests`: wrote the Playwright case and saw it fail with three breaks. Its locator changed later, when the message moved to the line.
- `frontend-ui-engineering`: the look at three widths and two text sizes, which found the hidden message and the cart that was too wide.
- `fixing-accessibility`: the message is linked to the field and announced (`role="alert"`), and the focus stays.
- `playwright-best-practices`: locators by role in the page object and web-first assertions.

**Cleaned up:** the Compose project `t84`, its volume and the image `vinyl-shop-app:t84`.

## Review (2026-12-25): APPROVED

No blocking findings. Checked again by the reviewer, on f5d7d22 (the branch with `main` merged in):

- Playwright: 23 of 23 against a stack of this branch (project `r84`, removed), and the new test 20 of 20 with `--repeat-each=20`.
- Frontend: 258 of 258 unit tests; lint of `frontend/` and `e2e/` clean. The contract tests run in `pr-gate`.
- Three things broken on purpose, one at a time: the cart not read again after a refusal (6 tests fail), the next page not looking at the stock (2 fail) and the button left on a sold out card (1 fails).
- Looked at a sold out record and a refused quantity, at 320 and 1280 pixels: no sideways scroll, and the reason is next to the field.
- The two decisions are accepted: the reason next to the field, and the next page reading the stock so that it does not wait 5 seconds.
- The four changed tests follow from the requirement, and none checks less than before.

**Nit, no change asked:** `catalogue.ts` decides by the text "Sold out" and the record page by a `soldOut` member. A test notices if that text changes.
