# Task 84: Show the stock limit in the shop

**Priority:** MEDIUM

[tag:phase-4] [tag:frontend] [tag:contract] [tag:M]

**Issue:** #132

**Description:** The pages tell the shopper about the limit: a sold out record cannot be added, and asking for too many copies shows why it was refused.

**Acceptance criteria:**
- [ ] On the catalogue and the record page, a record with stock 0 says "Sold out" and has no button to add it.
- [ ] When the shop refuses a quantity or an add, the page shows the message of the API, and the quantity, the total and the count in the header are the ones of the server.
- [ ] The next page does not wait for a refused change (Task 75).
- [ ] The pact has the refused change, and `frontend/pacts/` is regenerated.
- [ ] A UI E2E test asks for more copies than the stock and sees the error (plan, section 4).

**Verification:**
- [ ] `npm --prefix frontend test`, `run lint` and `run typecheck` pass.
- [ ] `./gradlew contractTest` passes and leaves no difference.
- [ ] Every Playwright test passes against the stack.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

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
