# Task 27: Frontend cart

**Priority:** HIGH

**Issue:** #12

[tag:phase-1] [tag:frontend] [tag:M]

**Description:** Cart UI: add from catalogue/detail, change quantity, remove, total from the API; the cart id lives in localStorage so the cart survives a reload and moving between pages.

**Acceptance criteria:**
- [x] Cart functions in the API client; cart created lazily on first add.
- [x] Cart page (`cart.html`) with lines, quantity controls, remove and total; cart count in the shared header on every page.
- [x] Reload and navigation between pages keep the cart; an unknown cart id (404) starts a new cart.
- [x] Vitest tests for cart state handling.

**Verification:**
- [x] Tests pass: `npm --prefix frontend test`
- [x] Manual check: add 2 records, change quantity, reload → same cart and total.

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

## Handoff (round 1, backlog-worker)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/49 (branch `feat/27-frontend-cart`)

**Summary:** "Add to cart" on every catalogue card and on the record page, a working `cart.html` (lines, quantity field, remove, total from the API), and the number of items in the header on every page. `state/cart-store.ts` keeps the cart id in localStorage and decides what a 404 means.

**Files changed (all under `frontend/src/`):**
- New: `api/cart.ts`, `state/cart-store.ts`, `components/add-to-cart.ts`, `pages/cart-view.ts`, and tests `api/cart.test.ts`, `state/cart-store.test.ts`, `pages/cart.test.ts`.
- Changed: `api/client.ts` (`sendJson`, `errorMessage`), `layout/header.ts`, `pages/cart.ts`, `pages/catalogue.ts`, `pages/record-detail.ts`, `pages/record-detail-view.ts` (the view carries the record id), `shared/dom.ts` (`focusHeading`), `shared/page.ts` (`renderPlaceholder` removed, nothing uses it any more), `styles.css`, and the existing client, header and record-detail tests.

**Tests:** `npm --prefix frontend test`: 93 passed of 93, 0 skipped (53 before). `run lint` and `run build`: clean. `./gradlew build` and the API smoke tests were not run locally; the PR pipeline runs them.

**Manual check** in the built-in browser:
- Packaged app (`docker compose up --build`, port 8080): first add with a double click gave one cart with quantity 2; a second record added from its detail page; quantity 2 → 5 with the arrow keys (total €147.00, focus kept); same cart, total and header count after a reload, on the catalogue and after "back".
- Vite dev server against the same app: unknown stored id (load, and four simultaneous adds → one new cart), double click on Remove, invalid quantity, failing requests, "Try again", emptying the cart, 320 px width without horizontal scroll.
- The containers and the dev server were stopped afterwards. The local database volume keeps the carts created.

**Decisions to check in review:**
- **404s:** the store never reads `detail`. After a 404 on add, change or remove it reads the cart: if that is a 404 too, the id is forgotten (an add then starts a new cart and is repeated there); otherwise the cart is kept. An item that is already gone counts as removed.
- **localStorage key** is `vinyl-shop.cartId` (exported as `CART_ID_KEY`; the Task 31 fixture needs it). A stored value that is not a UUID is ignored.
- **Actions are queued**, so quick clicks before the cart exists create one cart. An add that fails for any reason other than a 404 is not repeated, because `POST` is not idempotent.
- **Header count** is the number of copies, not of lines: "Cart (0)" when empty, plain "Cart" when the cart could not be read.
- **Sold-out records can be added**, as issue #12 says stock is not checked in v1.
- **"Try again" focus** (left over from Task 25) was small, so it is fixed on the catalogue and record pages: focus moves to the page heading.

**Red seen first:** `cart.test.ts` (API), `cart-store.test.ts` and `cart.test.ts` (page) failed on the missing modules; the header and `errorMessage` tests failed on the missing functions. The record-detail test failed once the view gained `id`, and its expected value was extended.

**Skills used:**
- test-driven-development: the red runs above, before each implementation.
- incremental-implementation: slices API client, store, then pages and header; tests run after each, lint and type-check from the store on.
- api-and-interface-design: the store's contract (`CartStore`, `CartApi`) has one failure rule for every action, and the API stays behind `src/api/`.
- frontend-ui-engineering: loading, empty and error states; existing tokens and styles; checked at 320 and 1024 px.
- fixing-accessibility: labelled quantity fields, errors linked with `aria-describedby`, status messages, button names that start with the visible text, focus kept or moved to the heading.
- anthropic-skills:built-in-browser: used for the manual check.

Considered and not invoked: source-driven-development (no new library or version), security-and-hardening (no auth or secrets; API text is set with `textContent`), documentation-and-adrs.

**Documentation:** none outside the code. No new command, configuration or endpoint; `docs/api-conventions.md` already describes the cart.

**Remaining issues:**
- The DOM wiring has no automated test until Tasks 31-32, by the project's choice of a Node-only Vitest.
- The Remove button ignores the second click of a double click, so it cannot hit the next record that moves under the pointer. The double click tried in the browser landed on the same button both times, so that case was not reproduced.
- The refresh after the browser restores a page from its back/forward cache was only checked with a synthetic `pageshow` event.
- A cart changed in another tab shows up after the next action or reload, not live.
- Two tabs that both make the very first add at the same moment could still create two carts; the last one is kept.
