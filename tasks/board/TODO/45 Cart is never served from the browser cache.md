# Task 45: Cart is never served from the browser cache

**Priority:** HIGH

**Issue:** #12

[tag:phase-1] [tag:api] [tag:bug] [tag:XS]

**Description:** Bug found at checkpoint C4. When the browser's Back button reloads a page after a cart change, the page can show the old cart: old quantity, old total and old header count (€120.90 shown, €145.80 in the API). The saved cart is right and a reload corrects the page. Cause: `GET /api/carts/{id}` is answered without `Cache-Control`, so the browser may reuse the stored response. The owner decided on 2026-12-22 to fix it before signing off C4.

**Acceptance criteria:**
- [ ] Every `/api/carts` response, errors included, is sent with `Cache-Control: no-store`. A test at the lowest layer that can catch it is written first and seen failing.
- [ ] Catalogue and record responses keep their current caching headers.
- [ ] After a cart change, Back with a page reload shows the current lines, total and header count, on the cart page and on the catalogue.
- [ ] The rule is documented in `docs/api-conventions.md`. If the header belongs in the OpenAPI contract, `docs/openapi.yaml` is updated on purpose; if not, the card says why.
- [ ] Task 32 lists the case "Back after a cart change shows the current cart".

**Verification:**
- [ ] `./gradlew build` passes.
- [ ] Browser check against the Compose stack: the C4 steps fail before the fix and pass after it.

**Dependencies:** 22, 27

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/java/.../controller/` (cart slice) and its tests
- `docs/api-conventions.md`
- `docs/openapi.yaml` (only if the header becomes part of the contract)
- `tasks/board/TODO/32 Playwright regression cases.md`

**Estimated scope:** XS
