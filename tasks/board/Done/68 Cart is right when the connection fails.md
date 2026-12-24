## Review report (2026-12-24, round 1): APPROVED

Reviewed at `059643d`, then merged with `main` (Task 67 had landed). No blocking findings.

**Checked by running it**
- `npm --prefix frontend test`: 196 of 196. Lint and type check pass in `frontend` and `e2e`. `traceability-check.mjs` passes.
- `npx playwright test` against a stack built from the branch: 16 of 16. The new test with `--repeat-each=60`: 60 of 60, without retries.
- In a real Chromium: a quantity, a removal and an add whose answer is lost, with the cart readable and not; and a quantity and a removal that never arrived. Every message agreed with what the API held. Leaving with a second change waiting showed the browser's question, and after staying the server had the last quantity.
- Six mutations of the change. Five were caught by a test. The sixth is finding 1.

**Points of the dispatch**
- `['add']` to `['add', 'get']` is still an exact list with one `add`, so a repeated add fails it. Not weaker.
- **Old count on the next page: it was there before.** A probe with the same steps against `main` and against this branch, alternating: one at a time, 0 of 60 on both; six in parallel, 13 of 120 on `main` and 7 of 120 on the branch. No change was lost in the 360 runs. The branch does not cause it, and nothing suggests that it makes it worse. The new E2E test does not depend on it, because it opens the cart again until the change appears, and a lost change would never appear.

**Findings, none blocking**
1. **Optional:** no test checks "The cart could not be changed. Check your connection and try again." any more (`cart.ts`, `changeErrorMessage`). With the text emptied, all 196 tests pass. It is still shown when a change is refused with a 404 and the cart then cannot be read. A case in `cart.dom.test.ts` would cover it.
2. **Optional:** `cart-store.test.ts`, the older test of the last confirmed cart, now also passes because the cart is read again after the `TypeError`. An `ApiError(500)` there would make it prove its own point again. Two other tests catch that bug today.
3. **Optional, limit in the handoff:** the "not certain" message is replaced when an overlapping second change fails with an error of the API. It needs a lost answer, a failed read and an API error in a row.
4. **FYI, follow-up:** the old count on the next page needs its own card. While it is decided, consider `keepalive: true` for changes: without it, a request that is on its way when the page closes is not guaranteed to arrive on a slow connection. No loss was seen locally.
5. **FYI, follow-up:** `README.md` line 86 still says that the owner decides about the first bug. It is a shared file, outside this task.

**Skill record of the worker:** present, with evidence, and covers the change type.
**Skills invoked for the review:** `review-test-pr` (0 blocking, 2 not blocking: findings 1 and 2), `playwright-best-practices`, `test-driven-development`, `fixing-accessibility` (the messages use the existing status elements; focus does not move), with `code-review-and-quality` preloaded.
**Cleaned up:** the Compose projects `r68` and `r68main`, their volumes and images.

# Task 68: Cart is right when the connection fails

**Priority:** MEDIUM

[tag:phase-3] [tag:bug] [tag:frontend] [tag:M]

**Description:** Two bugs of the cart and one missing test. From `explore-feature-4`, `explore-feature-5` and `explore-feature-8` in `docs/ai-in-qa.md`, accepted by the owner at C7 on 2026-12-24.

1. **A lost answer is shown as "nothing changed".** When the server saves a change but its answer is lost, the page says "The cart could not be changed. Check your connection and try again." and shows the old quantity; a reload shows the new one. The same happens with "The record could not be added", and a shopper who tries again gets two copies.
2. **A second change is lost without a warning.** The cart store sends one change at a time. If the shopper leaves the page before the first one is answered, the second one was never sent, and nothing says so.
3. **Missing test:** a quantity typed just before clicking a link is saved.

**Acceptance criteria:**
- [x] After an add, a change of quantity or a removal whose answer is lost, the page shows the cart that the server has, or says that it does not know whether the change was saved. It never says or suggests that nothing changed.
- [x] When the shopper leaves the page with a change that has not been sent, the change is saved or the browser warns before leaving.
- [x] Each bug has a test at the lowest layer that can catch it, seen failing before the fix.
- [x] A UI E2E test types a quantity, clicks a link without leaving the field first, and finds the new quantity in the cart. It is seen failing when the shop is broken for a moment.
- [x] An error answered by the API (404, 400) keeps its own message, and the error of a failed change still stays when a later change succeeds.

**Verification:**
- [x] By hand, against the Compose stack: lose the answer of a quantity and of an add (wrap `fetch` in the console), then reload. The page had not said anything false.
- [x] `npm --prefix frontend test`, `run lint` and `run typecheck` pass, `npm --prefix e2e test` passes against the stack, and `pr-gate` is green.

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

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/106

**Done**
- `cart-store.ts`: a change that was sent and got no answer is never sent again. The store reads the cart. A quantity or a removal that is already in it counts as a success; anything else rejects with `UnconfirmedChangeError`, which carries the cart that was read, or `undefined` when that failed too. Listeners and `lastConfirmed()` get the cart that was read, so the header is right as well.
- `cart-store.ts`: `beforeunload` asks before leaving while a change waits to be sent. That includes a first add whose cart is still being created, and an add that must be repeated in a new cart after a 404. The listener exists only while it is needed, because it can keep a page out of the back/forward cache.
- `cart.ts` and `add-to-cart.ts`: messages for the uncertain cases. Errors of the API keep their own message.
- `cart.spec.ts`: the test of a quantity typed just before clicking a link.
- `docs/traceability.md`: the new tests in three rows of story #12.

**Decisions**
- An add without an answer is always "not certain", also when the count went up: another tab may have added the copy. The message gives the copies now in the cart.
- The old messages stay for the cases where they are true: the change was never sent (no cart could be created, or the browser blocks localStorage).
- No warning for a change that is already on its way: it reaches the shop, and the warning would appear in the everyday case of typing a quantity and clicking a link.

**Existing assertions that changed**
- The messages after a network failure in the two DOM tests and in `cart.spec.ts`.
- `cart-store.test.ts`, `does not repeat an add...`: the requests are now `add`, `get` instead of `add`. It still proves that there is only one add.

**Tests**
- `npm --prefix frontend test`: 196 of 196 (177 before). Before the fix, 16 of the 19 new tests and the 3 tests with changed assertions failed. The other 3 protect behaviour that must not change: `is not uncertain when the cart for the first add could not be created`, `says that the record was not added when its new cart could not be created`, `does not report reading the cart`. Coverage: 97.3% of lines.
- `run lint` and `run typecheck` pass in `frontend` and `e2e`. `traceability-check.mjs` passes.
- `npx playwright test` against the stack: 16 of 16. The new test: 60 of 60 with `--repeat-each=60`. With the field changed to save only on Enter, it failed (expected 4, received 1).
- By hand, with a script that wraps `fetch` in a real Chromium: the answer of an add and of a quantity lost, with and without the cart readable, then a reload. No message was false. Leaving with a second change waiting showed the browser's question, and after staying both changes were saved.
- `pr-gate`: left unticked above; see the PR.

**Remaining**
- **Found while testing:** after typing a quantity and clicking a link, the next page can read the cart before the shop has finished saving, and show the old count until the next load. It happened in 1 of 60 runs one at a time, and in 6 of 20 with tests in parallel. The server had the new quantity in all 60 of the runs where it was checked. The first version of the E2E test failed because of this; it now opens the cart again until the change appears. Not fixed here: it needs its own decision.
- When the cart cannot be read, the page still shows the last cart it knew, next to the message that says the change is uncertain. If a second, overlapping change then fails with an error of the API, that error replaces the message.
- A quantity that is typed, but whose field was never left, is not a change yet: closing the tab then loses it without a question.
- `README.md` (line 86) still says that the owner decides what to do with the first bug. It is a shared file and was not edited.

**Cleaned up:** the Compose project `t68`, its volume and its image `vinyl-shop-app:t68`. The shared tag `vinyl-shop-app:local` was not used.

**Skills used**
- `test-driven-development`: 19 tests seen failing before the fix, then one of them again for the add refused with a 404.
- `incremental-implementation`: store and pages first, then the 404 case, then the E2E test, with the suite run after each.
- `frontend-ui-engineering`, `fixing-accessibility`: the messages use the existing `role="status"` elements, and the focus does not move.
- `playwright-best-practices`: role locators and web-first assertions, and repeated runs, which found the race.
- `write-tests`: used only to check the layer and conventions of the E2E test, which was already written. It asked for the check of the address after the click.
- `debugging-and-error-recovery`: a probe of 60 runs told a lost change from a late one before the test was changed.
