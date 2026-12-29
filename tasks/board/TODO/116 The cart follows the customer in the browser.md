# Task 116: The cart follows the customer in the browser

**Priority:** HIGH

[tag:phase-5] [tag:frontend] [tag:e2e] [tag:M]

**Issue:** #167

**Description:** The browser keeps the id of the cart in `localStorage`. It has to change to the cart of the customer after logging in, and be forgotten after logging out.

**Acceptance criteria:**
- [ ] After logging in, the header and the cart page show the joined cart, also in the next page and after a reload.
- [ ] After logging out, the browser shows an empty cart, and Back does not show data of the customer.
- [ ] When the login expires, the shop says so and lets them log in again, and the cart is not lost.
- [ ] A cart change that is still on its way when the shopper logs in is not lost or applied twice (Tasks 68 and 75).

**Verification:**
- [ ] `npm --prefix frontend test -- --coverage`, `run lint` and `run typecheck` pass.
- [ ] `./gradlew contractTest` passes and leaves no difference.
- [ ] Every Playwright test passes against the stack.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 115

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/state/cart-store.ts`, `frontend/src/layout/header.ts`, `frontend/src/pages/login.ts`, and their tests
- `e2e/tests/` (the test file of accounts)
- `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- A cart of a customer is a 404 when the login has ended. The conventions say how the page tells it from a cart that does not exist.
- Another tab can still have the old cart id: say in the handoff what happens there, and test it.
- Say in the handoff which layer tests each case. Task 124 needs to know it. Do not leave out a test to make room for a simulated bug.
