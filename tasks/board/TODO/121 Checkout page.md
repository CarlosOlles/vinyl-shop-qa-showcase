# Task 121: Checkout page

**Priority:** HIGH

[tag:phase-5] [tag:frontend] [tag:contract] [tag:e2e] [tag:M]

**Issue:** #168

**Description:** From the cart, the customer writes the address, chooses the country, sees the final total and places the order.

**Acceptance criteria:**
- [ ] Choosing a country shows the shipping and the total that the API calculated.
- [ ] Placing the order leads to its page, and the count of the header is empty. A double click places one order.
- [ ] When the order is refused, the page says why, keeps what was typed, and shows the new total or the record that is missing.
- [ ] The page says that the shop is a demo: nobody pays and nothing is sent, so no real data is needed.
- [ ] The pact has the new requests and one refusal. A `@smoke` test goes from the cart to the order.
- [ ] Without a login, the page leads to the login and to the sign-up, and back with the same cart. An empty cart shows a message and a link to the catalogue.
- [ ] Without an answer, or with an error of the server, the page does not say that the order was not placed. It tells the customer to look at their orders before trying again.

**Verification:**
- [ ] `npm --prefix frontend test -- --coverage`, `run lint` and `run typecheck` pass.
- [ ] `./gradlew contractTest` passes and leaves no difference.
- [ ] Every Playwright test passes against the stack.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 118, 120

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/checkout.html`, `vite.config.ts`, `frontend/src/pages/checkout.ts` and its tests
- `frontend/src/pages/cart.ts`, `frontend/src/state/cart-store.ts`
- `frontend/src/api/` and its pact
- `e2e/` (a page object and a test file)
- `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- An order without an answer may have been placed, like a change of the cart (Task 68).
- The stock used by the browser tests follows the rule of Task 118.
