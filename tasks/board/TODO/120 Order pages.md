# Task 120: Order pages

**Priority:** MEDIUM

[tag:phase-5] [tag:frontend] [tag:contract] [tag:M]

**Description:** A page with the customer's orders and another with one order. The second is also where the checkout ends (Task 121).

**Acceptance criteria:**
- [ ] The list shows date, total and pages, and a customer without orders sees a message.
- [ ] The detail shows the lines, the address, the discount, the shipping, the total and the VAT included in it.
- [ ] Without a login, both pages lead to the login page and back.
- [ ] The pact has the list, the detail, its 404 and its 401.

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
- The API sends dates in UTC (`docs/api-conventions.md`, section 2). Say in which time zone the page shows them, and test an order placed near midnight.
