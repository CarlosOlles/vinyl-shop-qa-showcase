# Task 68: Cart is right when the connection fails

**Priority:** MEDIUM

[tag:phase-3] [tag:bug] [tag:frontend] [tag:M]

**Description:** Two bugs of the cart and one missing test. From `explore-feature-4`, `explore-feature-5` and `explore-feature-8` in `docs/ai-in-qa.md`, accepted by the owner at C7 on 2026-12-24.

1. **A lost answer is shown as "nothing changed".** When the server saves a change but its answer is lost, the page says "The cart could not be changed. Check your connection and try again." and shows the old quantity; a reload shows the new one. The same happens with "The record could not be added", and a shopper who tries again gets two copies.
2. **A second change is lost without a warning.** The cart store sends one change at a time. If the shopper leaves the page before the first one is answered, the second one was never sent, and nothing says so.
3. **Missing test:** a quantity typed just before clicking a link is saved.

**Acceptance criteria:**
- [ ] After an add, a change of quantity or a removal whose answer is lost, the page shows the cart that the server has, or says that it does not know whether the change was saved. It never says or suggests that nothing changed.
- [ ] When the shopper leaves the page with a change that has not been sent, the change is saved or the browser warns before leaving.
- [ ] Each bug has a test at the lowest layer that can catch it, seen failing before the fix.
- [ ] A UI E2E test types a quantity, clicks a link without leaving the field first, and finds the new quantity in the cart. It is seen failing when the shop is broken for a moment.
- [ ] An error answered by the API (404, 400) keeps its own message, and the error of a failed change still stays when a later change succeeds.

**Verification:**
- [ ] By hand, against the Compose stack: lose the answer of a quantity and of an add (wrap `fetch` in the console), then reload. The page had not said anything false.
- [ ] `npm --prefix frontend test`, `run lint` and `run typecheck` pass, `npm --prefix e2e test` passes against the stack, and `pr-gate` is green.

**Dependencies:** 27, 32, 47

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/state/cart-store.ts`, `frontend/src/pages/cart.ts`, `frontend/src/components/add-to-cart.ts` and their tests
- `e2e/tests/cart.spec.ts`
- `docs/traceability.md` (story #12)

**Estimated scope:** M

**Notes:**
- A lost answer and a request that never arrived look the same to the browser: `fetch` rejects in both. Reading the cart again is one way to know, and it can fail too.
- `cart.dom.test.ts` and `add-to-cart.dom.test.ts` expect the present messages after a network failure. This card is the decision that lets them change; no other assertion becomes weaker.
- Two tabs that make the first add at the same moment (`explore-feature-2`) stay a known limit and are not part of this task.
- Task 69 also edits `cart.spec.ts`: do not run both at the same time.
