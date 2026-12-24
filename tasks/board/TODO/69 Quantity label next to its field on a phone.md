# Task 69: Quantity label next to its field on a phone

**Priority:** LOW

[tag:phase-3] [tag:bug] [tag:frontend] [tag:ui-e2e] [tag:XS]

**Description:** On a screen 375 pixels wide, the "Quantity" label of a cart line starts at 298 pixels and its field at 16, on the next row, so they do not look related. `.cart-line` is a flex container that wraps, and the label and the field are separate items. Screen readers are not affected. From `explore-feature-6` in `docs/ai-in-qa.md`, accepted by the owner at C7 on 2026-12-24.

**Acceptance criteria:**
- [ ] At 375 pixels, the label of every cart line is directly above or beside its field.
- [ ] A UI E2E test with that screen size checks the position of both, and was seen failing before the fix. Only a real browser computes the layout.
- [ ] On a wide screen the line looks as before, and the label is still tied to its field.

**Verification:**
- [ ] Screenshots of the cart at 375 and 1280 pixels, before and after.
- [ ] `npm --prefix frontend run lint`, `npm --prefix e2e run lint` and `run typecheck` pass, `npm --prefix e2e test` passes against the stack, and `pr-gate` is green.

**Dependencies:** 27, 32

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/styles.css`, `frontend/src/pages/cart.ts`
- `e2e/tests/cart.spec.ts`, `e2e/pages/cart-page.ts`

**Estimated scope:** XS

**Notes:**
- Task 68 also edits `cart.ts` and `cart.spec.ts`: do not run both at the same time.
