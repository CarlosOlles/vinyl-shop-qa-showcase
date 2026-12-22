## Review (round 2, reviewer): APPROVED

Reviewed commit `90e72d6` (PR #49): the changes since round 1, against that round's findings. No blocking issues.

1. **Wrong cart after a failed change: fixed.** The store remembers every confirmed answer (`lastConfirmed()`), shown or not, and the page goes back to that one. In the packaged app, with chosen requests made to fail, page, header and API agreed in both scenarios: 2 → 5 applied and → 6 failed gives quantity 5, €174.00, "Cart (7)"; a removal applied and the next change failed keeps the record out, €147.00. The new unit test fails when the assignment is removed, and when only the newest change is remembered (the original mistake).
2. **"Another tab" rule in `readCart()`: covered.** Removing `storedId() === id` now fails one test; in round 1 it survived.
3. **Error of an older overlapping change stays visible: correct, no unit test required.** Checked in the browser: older fails and newer succeeds (error stays, amounts right), the next change clears it, both fail, and a success after that. It is one condition on the notice in `cart.ts`, which the Node-only Vitest cannot load, and a mistake there affects a message, not the cart or its total. **FYI:** a good candidate for a Playwright case with a failing route in Task 32.

**Still open, accepted:** "Check your connection" is shown when localStorage is blocked (optional in round 1); the limits listed in the handoffs.

**Evidence:** `npm --prefix frontend test`: 96 passed of 96, 0 skipped; `run lint` clean; three mutations of `cart-store.ts`, all caught, file restored. `pr-gate`, `build-and-smoke`, `frontend-lint` and `actionlint` pass on `90e72d6`. `./gradlew build` and the API smoke tests were not run locally. Browser edits were scripted; the Compose stack was stopped afterwards. Only owned paths changed; no documentation change was needed. The worker's skill record is present, with evidence.

**Skills:** those invoked in round 1 (test-driven-development, frontend-ui-engineering, fixing-accessibility, security-and-hardening, anthropic-skills:built-in-browser), still loaded and applied here; code-review-and-quality preloaded.

---

## Review (round 1, reviewer): CHANGES_REQUESTED

Reviewed commit `93f66a6` (PR #49). One blocking defect, one missing test; the rest is in good shape.

### Required

1. **The cart page shows a wrong cart and total when a change fails right after one that succeeded** (`frontend/src/pages/cart.ts`, `change()`). `shownCart`, the cart to go back to after a failure, is only set in `showCart()`. The answer to a change is not shown when a newer change is waiting, so it is not remembered either. If the newer change then fails, `showCart(shownCart)` brings back the cart from before **both** changes. Reproduced against the packaged app, with only the second request made to fail:
   - Quantity 2 → 5 (applied), then → 6 (network error): the page shows quantity 2 and total €99.30; the API has 5 and €174.00; the header, updated by the store, says "Cart (7)".
   - Remove "Miles Davis Volume 1" (applied), then change another line (network error): the removed record is back in the list and the total is still €99.30; the API has €147.00.

   The page stays wrong until the next successful change or a reload. Pressing the arrow keys in the quantity field queues changes like this in normal use.
   **Fix:** remember every successful answer, shown or not (in `change()`, set `shownCart = cart` before comparing `thisChange` with `latestChange`).
   **Test:** pin it with a unit test that fails first. `cart.ts` cannot be loaded in the Node-only Vitest, so put the "last known cart" where it can be tested without the DOM (for example in the store, which already sees every answer).

2. **Untested rule in `readCart()`** (`frontend/src/state/cart-store.ts`): "another tab may have started a new cart in the meantime: keep that one". Removing the `storedId() === id` condition leaves all 93 tests green, although losing a valid cart is the risk the test file names. Add a case where the stored id changes while the `GET` that answers 404 is in flight.

### Optional

- When the older of two overlapping changes fails and the newer one succeeds, the success message replaces the error at once, so the shopper may never learn that the first change was lost. The lines and total shown are right.
- With localStorage blocked, the messages say "Check your connection", which is not the cause. The page keeps working and no cart is created on the server.

### Checked, no findings

- **404s:** an unknown id gives `add` 404 → `GET` 404 → one new cart, also with two quick adds. A repeated `DELETE` on the real API keeps the cart and its id. A record removed elsewhere is announced as "no longer in your cart".
- **Double click on Add:** four quick first adds (two on one record) sent one `POST /api/carts` and four item requests; the header showed 4.
- **Double click on Remove:** the case the worker could not reproduce. With an instant `DELETE` answer and a native double click, the second click (`detail=2`) landed on the next record's button and was ignored; only the first record was removed.
- **localStorage:** a corrupt value is ignored and replaced on the next add; blocked storage fails the add with a message and sends no request.
- **Focus and announcements:** focus stays in the field after a quantity change and moves to the heading after a removal, including the last one; the status text says what happened. An invalid quantity sets `aria-invalid` and `aria-describedby`, and a valid one clears them.
- **Security:** API text only through `textContent`; the stored id is checked and encoded in the path; no secrets.
- **Scope and docs:** only owned paths changed, no new dependency. Leaving the docs unchanged is right: `docs/api-conventions.md` covers the cart and there is no new command.
- **Worker's skill record:** present, with evidence, and it covers the change type.

### Evidence

- `npm --prefix frontend test`: 93 passed of 93, 0 skipped. `run lint` and `run build`: clean.
- PR checks (`pr-gate`, `build-and-smoke`, `frontend-lint`, `actionlint`, SonarCloud): all pass. `./gradlew build` and the API smoke tests were not run locally.
- Six mutations of `cart-store.ts`: five caught, one survived (finding 2). File restored.
- Browser checks used the Compose stack on port 8080 (stopped afterwards; the local volume keeps the test carts). Except for the native double click, clicks and edits were scripted.
- Not checked: a real back/forward cache restore, "Try again" on the three pages, a screen reader, narrow widths.

**Skills invoked:** test-driven-development, frontend-ui-engineering, fixing-accessibility, security-and-hardening, anthropic-skills:built-in-browser; code-review-and-quality preloaded.

---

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

## Handoff (round 2, backlog-worker)

**Answers to the review:**
1. **Wrong cart after a change fails right behind one that succeeded: fixed.** The page only remembered the last cart it had *shown*. The store now keeps the last cart the API confirmed (`lastConfirmed()`), shown or not, and `change()` in `pages/cart.ts` goes back to that one; the page's own copy is gone.
   Test: "is the one after the change that succeeded when the next one fails" in `cart-store.test.ts`. It was written first and failed because `lastConfirmed` did not exist. With the store changed to skip answers while a newer change waits (the original mistake), it fails with quantity 2 instead of 5.
2. **Untested "another tab" rule: covered.** "keeps a cart that another tab started while the unknown one was being read" replaces the stored id while the `GET` that answers 404 is on its way. Removing `storedId() === id` makes it fail (the id is gone); the condition was put back.

**Optional findings:**
- Error of an older overlapping change replaced by the newer one's success message: fixed. The error stays until the next change starts. No unit test, because it is DOM wiring; checked in the browser.
- "Check your connection" when localStorage is blocked: left as it is. It is rare, nothing is lost, and it needs its own message.

**Files changed:** `frontend/src/state/cart-store.ts`, `frontend/src/state/cart-store.test.ts`, `frontend/src/pages/cart.ts`.

**Tests:** `npm --prefix frontend test`: 96 passed of 96, 0 skipped. `run lint` and `run build`: clean. `./gradlew build` and the API smoke tests were not run locally; the PR pipeline runs them.

**Browser check** on the packaged app (Compose, port 8080, stopped afterwards), with scripted edits and chosen requests made to fail. Page, header and API agreed each time:
- 2 → 5 applied, → 6 failed: quantity 5, €174.00, "Cart (7)".
- "Miles Davis Volume 1" removed, next change failed: it stays removed, €147.00.
- First of two changes failed, second applied: right quantities, and the error stays visible.

**Skills used:**
- test-driven-development: the red run and the two mutations above.
- debugging-and-error-recovery: cause found in where the cart was remembered, fixed there, and the reported scenarios repeated on the real app.
- anthropic-skills:built-in-browser: used for the browser check.

Considered and not invoked: frontend-ui-engineering and fixing-accessibility (no new element or control this round).

**Documentation:** none needed; no command, configuration or endpoint changed.

**Remaining issues:** those of round 1, except the Remove double click, which the reviewer reproduced and found working.
