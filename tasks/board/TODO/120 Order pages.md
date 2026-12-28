# Task 120: Order pages

**Priority:** MEDIUM

[tag:phase-5] [tag:frontend] [tag:contract] [tag:M]

**Issue:** #169

**Description:** A page with the customer's orders and another with one order. The second is also where the checkout ends (Task 121).

**Acceptance criteria:**
- [ ] The list shows the number, the date and the total of each order, and its pages. A customer without orders sees a message and a link to the catalogue.
- [ ] The detail shows the number, the date, the lines, the address, the subtotal, the discount and its code, the shipping, the total and the VAT included in it.
- [ ] Without a login, both pages lead to the login page and back.
- [ ] The pact has the list, the detail, its 404 and its 401.
- [ ] The date is the one of Madrid, whatever the time zone of the browser. An order without a code has no discount line.
- [ ] A page of the list that does not exist links to the last one. Going back after logging out does not show an order.

**Verification:**
- [ ] `npm --prefix frontend test -- --coverage`, `run lint` and `run typecheck` pass.
- [ ] `./gradlew contractTest` passes and leaves no difference.
- [ ] Every Playwright test passes against the stack.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 119

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/orders.html`, `frontend/order.html`, `vite.config.ts`, and their pages in `frontend/src/pages/`
- `frontend/src/api/` (a new module and its pact)
- `e2e/` (page objects and one test)
- `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- The API sends dates in UTC (`docs/api-conventions.md`, section 2). The page shows the date of Madrid: test an order placed near midnight, with the browser in another time zone, in winter and in summer.
