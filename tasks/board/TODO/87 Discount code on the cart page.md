# Task 87: Discount code on the cart page

**Priority:** MEDIUM

[tag:phase-4] [tag:frontend] [tag:contract] [tag:M]

**Issue:** #133

**Description:** The shopper types a code in the cart and sees the subtotal, the discount and the total.

**Acceptance criteria:**
- [ ] The form has a label, works with the keyboard, and announces the result. A refused code shows the message of the API and stays in the field.
- [ ] The page shows the three amounts of the server and never calculates one.
- [ ] A code that expired inside the cart is still shown, with a message that says so.
- [ ] The code can be removed, and it is still there after a reload.
- [ ] The pact has applying, removing and a refused code, and `frontend/pacts/` is regenerated.
- [ ] One UI E2E test applies a code, changes a quantity and checks the total.

**Verification:**
- [ ] `npm --prefix frontend test`, `run lint` and `run typecheck` pass.
- [ ] `./gradlew contractTest` passes and leaves no difference.
- [ ] Every Playwright test passes against the stack.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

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
