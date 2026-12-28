# Task 123: Wishlist in the shop

**Priority:** MEDIUM

[tag:phase-5] [tag:frontend] [tag:contract] [tag:M]

**Description:** Records can be saved to the wishlist, and a page shows it and lets the customer add them to the cart.

**Acceptance criteria:**
- [ ] The record page shows whether the record is in the list, and adds or removes it. Without a login, it leads to the login page and back to the record.
- [ ] The wishlist page shows the records, removes them and adds them to the cart. A sold out one cannot be added to the cart.
- [ ] The state is told to assistive technology, not only by a colour or an icon.
- [ ] The pact has reading, adding and removing.

**Verification:**
- [ ] `npm --prefix frontend test -- --coverage`, `run lint` and `run typecheck` pass.
- [ ] `./gradlew contractTest` passes and leaves no difference.
- [ ] Every Playwright test passes against the stack.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 121, 122

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/wishlist.html`, `vite.config.ts`, `frontend/src/pages/wishlist.ts` and its tests
- `frontend/src/pages/record-detail.ts`, `frontend/src/layout/header.ts`
- `frontend/src/api/` (a new module and its pact)
- `e2e/` (a page object and one test)
- `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- It waits for 121 only because both change the header and the cart store.
- Use `add-to-cart.ts` again instead of a second button.
