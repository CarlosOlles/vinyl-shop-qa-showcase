# Task 27: Frontend cart

**Priority:** HIGH

**Issue:** #12

[tag:phase-1] [tag:frontend] [tag:M]

**Description:** Cart UI: add from catalogue/detail, change quantity, remove, total from the API; the cart id lives in localStorage so the cart survives a reload and moving between pages.

**Acceptance criteria:**
- [ ] Cart functions in the API client; cart created lazily on first add.
- [ ] Cart page (`cart.html`) with lines, quantity controls, remove and total; cart count in the shared header on every page.
- [ ] Reload and navigation between pages keep the cart; an unknown cart id (404) starts a new cart.
- [ ] Vitest tests for cart state handling.

**Verification:**
- [ ] Tests pass: `npm --prefix frontend test`
- [ ] Manual check: add 2 records, change quantity, reload → same cart and total.

**Dependencies:** 22, 25

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/cart.html`
- `frontend/src/api/cart.ts`
- `frontend/src/pages/cart.ts`
- `frontend/src/pages/catalogue.ts` ("Add to cart" on each record; Task 26 also edits it)
- `frontend/src/pages/record-detail.ts` (wires the "Add to cart" button from Task 25)
- `frontend/src/layout/header.ts`
- `frontend/src/state/cart-store.ts`
- `frontend/src/state/cart-store.test.ts`

**Estimated scope:** Medium
