# Task 87: Discount code on the cart page

**Priority:** MEDIUM

[tag:phase-4] [tag:frontend] [tag:contract] [tag:M]

**Issue:** #133

**Description:** The shopper types a code in the cart and sees the subtotal, the discount and the total.

**Acceptance criteria:**
- [x] The form has a label, works with the keyboard, and announces the result. A refused code shows the message of the API and stays in the field.
- [x] The page shows the three amounts of the server and never calculates one.
- [x] A code that expired inside the cart is still shown, with a message that says so.
- [x] The code can be removed, and it is still there after a reload.
- [x] The pact has applying, removing and a refused code, and `frontend/pacts/` is regenerated.
- [x] One UI E2E test applies a code, changes a quantity and checks the total.

**Verification:**
- [x] `npm --prefix frontend test`, `run lint` and `run typecheck` pass.
- [x] `./gradlew contractTest` passes and leaves no difference.
- [x] Every Playwright test passes against the stack.
- [x] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 86

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/pages/cart.ts`, `frontend/src/state/cart-store.ts`, `frontend/src/api/cart.ts` and their tests
- `frontend/pacts/`
- `e2e/tests/cart.spec.ts`, `e2e/pages/cart-page.ts`
- `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- The store has one queue for all the changes of a cart. A code goes through it too.
- The note of Task 75 only knows a record and its quantity: decide what happens when the shopper leaves right after applying a code, and write it down.


## Handoff (round 1, 2026-12-25)

### What was done

- The cart page has a form for the code and shows the subtotal, the discount and the total as the server sends them. The page only adds the currency and the minus sign.
- A code in the cart is shown with a Remove button. An expired one says so in red.
- A refused code (400, 404, 409) stays in the field, with the message of the API next to it (`role="alert"`, `aria-describedby`, `aria-invalid`). Other errors go to the notice at the top and do not mark the field.
- Cart store: `applyDiscountCode` and `removeDiscountCode` use the queue of the cart. The note for the next page can now describe a code too.
- The pact has four more interactions: apply, remove, unknown code (404) and expired code (409). The provider test has four more states, which create their own codes.

### Decision: the shopper leaves right after applying a code

The code is treated like a quantity (Task 75). It is written in the header of `cart-store.ts`.

- The browser delivers the request although the page is gone, and the next page waits until the cart has the code, 5 seconds at most.
- **Cost:** if the shop refused the code, the next page cannot know it. It waits the 5 seconds, then shows the cart without the code and without the reason. This only happens when the shopper leaves before the answer arrives.
- **Rejected:** no waiting, because the page would show a total that is about to change. Sending the code again to find out, because another tab may have replaced it since.

### Other decisions

- The page does not check an empty code: the API answers `code must not be empty.` and the page shows it. So the rule is in one place.
- After a 404 the store reads the cart, because the API gives the same status for a missing cart and a missing code.
- `change()` in `cart.ts` now shows any 4xx next to its field, not only a 409. For quantities nothing else changes: the store already handles their 404.
- After the code is removed, the focus goes to the heading, as after removing a record.

### Checks

- `npm --prefix frontend test`: 288 of 288; 97.89% of lines with `--coverage`. `run lint` and `run typecheck` pass, also in `e2e/`.
- `./gradlew build`: passes. `:app:test` 512, contract 21; 0 failed, 0 skipped.
- `./gradlew contractTest`: passes. Run again after the commit, it leaves no difference.
- Playwright against my own stack (project `t87`, removed afterwards): 24 of 24.
- `traceability-check.mjs`: passes. `pr-gate` is checked on the pull request.
- In a real browser, with a script that is not in the repository: the form with Tab and Space, no sideways scroll at 375 and 320 pixels nor at 320 with the text at 200%, and a code that is still being saved when the next page reads the cart.
- The unit tests of the client, the store and the page were seen failing first. The UI test was written after the page, so I broke the page twice to check it: the form reloading the page, and the total showing the subtotal. It failed both times. The pact tests were not seen failing.

### Changed tests that already existed

- Example carts have the four new members, because the type requires them.
- `cart.test.ts`: `shows every line and the total the API sent` is now `shows every line and the amounts the API sent`, with two more amounts.

### Documentation

- `docs/traceability.md`: story #133 is complete, with the scenario "The cart page". `tasks/plan.md`: 87.
- `CHANGELOG.md` is not changed: it describes v1.0.0.

### Skills used

- `test-driven-development`: tests first for the client, the store and the page.
- `incremental-implementation`: client, store, page, pact, UI test; each one green before the next.
- `source-driven-development`: Pact matchers (docs.pact.io), `autocapitalize` (MDN) and the errors of a field (WCAG technique ARIA21).
- `frontend-ui-engineering`: existing spacing and colours, checked at 1024, 375 and 320 pixels.
- `fixing-accessibility`: names, error linked to its field, focus after a removal.
- `playwright-best-practices`: locators by role and assertions that wait.
- Not used: `api-and-interface-design` (the API does not change), `security-and-hardening` (the only new input is shown as text, and a test checks it).

- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/144
