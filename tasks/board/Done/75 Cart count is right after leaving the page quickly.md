# Task 75: Cart count is right after leaving the page quickly

**Priority:** MEDIUM

[tag:phase-3] [tag:bug] [tag:frontend] [tag:M]

**Description:** The shopper types a quantity in the cart and clicks a link at once. The change is sent while the page closes, and the next page can read the cart before the shop has finished saving. It then shows the old count until the next load. Found while testing Task 68; approved by the owner on 2026-12-24.

Measured in the review of Task 68, with six tests in parallel: 13 of 120 runs on `main` before that task, 7 of 120 after it. One at a time: 0 of 60. No change was lost in any run.

**Acceptance criteria:**
- [x] When the shopper leaves a page with a change that was sent and has no answer yet, the next page ends up showing the cart with that change, in the header and in the cart, without a reload. This holds for a quantity, a removal and an add.
- [x] If the change never reaches the shop or is refused, the next page stops waiting after a short, bounded time and shows the cart that the server has. It never shows a cart that the server did not send.
- [x] A normal page load, with no such change, sends no extra request and is not slower.
- [x] A change that is on its way when the page closes is still delivered by the browser (`keepalive`), or the card explains with the official documentation why that is not used.
- [x] The bug has tests at the lowest layer that can catch it, seen failing before the fix. They force the order of events; they do not depend on a lucky race.
- [x] A UI E2E test delays the saving of the change, clicks a link, and finds the new count in the header without opening the page again. It is seen failing without the fix.

**Verification:**
- [x] `npm --prefix frontend test`, `run lint` and `run typecheck` pass in `frontend`, and lint and type check in `e2e`.
- [x] Every Playwright test passes against the stack, and the new one passes with `--repeat-each=30` and several workers.
- [x] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 68

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/state/cart-store.ts`, `frontend/src/api/client.ts` and their tests
- `e2e/tests/cart.spec.ts`
- `docs/traceability.md` (story #12)

**Estimated scope:** M

**Notes:**
- Every page creates its own cart store (ADR 0005), so the next page knows nothing about the change of the previous one. Some small note kept in the browser is probably needed.
- A lock of the Web Locks API is released when the page closes, not when the request ends, so it does not solve this alone.
- Do not hold the navigation until the answer arrives: a slow shop would then look frozen.
- Task 76 edits `cart.dom.test.ts` and the same rows of `docs/traceability.md`. It merges first.

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/120

**Done**
- `cart-store.ts`: while a change has no answer, a note in `localStorage` (`vinyl-shop.sentChange`) holds the record, its quantity after the change and the time it was sent. A page that loads the cart and finds a note reads the cart every 250 ms until the change is there, for at most 5 seconds after it was sent. Then it removes the note. Without a note there is one read, as before.
- `client.ts`: changes are sent with `keepalive`, so the browser finishes them after the page is gone (https://developer.mozilla.org/en-US/docs/Web/API/RequestInit#keepalive).
- `docs/traceability.md`: the new tests, in the row "Cart survives a reload and navigation". The summary table does not change.

**Decisions**
- The page waits before it shows a cart, instead of showing the old one and correcting it. Meanwhile the header shows "Cart" without a number and the cart page shows "Loading cart…". This needed no change in the pages.
- The 5 seconds count from the moment the change was sent, not from the page load. An old note never delays a page, and neither does a clock that was set back.
- The note is removed when the shop answers, also with an error, and when the page could read the cart after a lost answer. If both fail it stays, because the page may be closing.
- No ADR: the note is a detail of the store, and ADR 0005 already says that state shared by pages is stored explicitly. No command or setting changed, so `CLAUDE.md` and the READMEs stay as they are.

**Existing test that changed**
- `cart.spec.ts`, `a quantity typed just before clicking a link is saved`: it opened the cart again and again until the change appeared, because of this bug. It now opens it once, which is stricter.

**Tests**
- Before the fix, 9 of the new unit tests failed, and the new E2E test failed with "Cart (1)" instead of "Cart (4)". The other new unit tests protect what must not change: one read when there is nothing to wait for, and an end to the wait.
- `npm --prefix frontend test`: 217 of 217, after merging `main` with Task 76. Lint and type check pass in `frontend` and `e2e`. `test:pact`: 14 of 14, and `frontend/pacts/` did not change. `traceability-check.mjs` passes.
- `npx playwright test` against the stack, before that merge (which changed no production code): 18 of 18. The new test and the one before it, `--repeat-each=30 --workers=6`: 60 of 60.
- The E2E test with only `keepalive`, or with only the note: it failed 10 of 10 times in both. So it also proves that `keepalive` is needed.
- Breaking the store in eight ways made a unit test fail each time: no time limit, a time in the future accepted, the note kept after an answer, a refusal, a reported loss or the end of the wait, the note always removed after a loss, and an unknown quantity taken as 0.
- With a script in Chromium: an add and a removal held until the next page had read the old cart gave the right count. A change that never arrived showed the cart of the shop after 5.5 s. A normal load of the cart page read the cart once.

**Limits**
- If the shop needs more than 5 seconds to save, the next page shows the old cart until the next load. The change is not lost.
- There is one note per browser, not per tab. If two tabs change the cart within the same moment and one is left, its next page may not wait. Also, an add in a tab that has not seen a copy added in another tab can wait for the wrong quantity: it then shows the cart too early or after the 5 seconds.
- An add made when the page could not read the cart makes the next page wait the full 5 seconds, because nobody knows how many copies to expect.
- Only Chromium was tested, as in the whole E2E suite.

**Cleaned up:** the Compose project `t75`, its volume and the image `vinyl-shop-app:t75`.

**Skills used**
- `test-driven-development`: unit and E2E tests seen failing before the fix; two mutants survived at first, which led to one more test and to removing a condition that was not needed.
- `incremental-implementation`: tests, then store and client, then the E2E runs, then the simplification, with the suite run after each.
- `source-driven-development`: `keepalive` and `route.continue` checked in the MDN and Playwright documentation.
- `playwright-best-practices`: the order is forced with `page.route` and `waitForResponse`, with web-first assertions and repeated runs.
- `frontend-ui-engineering`: the wait uses the loading states that exist; no markup changed.
- `debugging-and-error-recovery`: the race was made reproducible first, by holding the request.

Considered and not used: `fixing-accessibility`, because no element or message changed.

## Review (2026-12-24, round 1): APPROVED

Reviewed at `e0508eb`, with the working copy clean. No blocking findings.

**Tests run by the reviewer**
- `npm --prefix frontend test`: 217 of 217. Lint and type check pass in `frontend` and `e2e`. `traceability-check.mjs` passes.
- `npx playwright test` against a stack built from this branch: 18 of 18. The new test and the one that lost its retry loop, `--repeat-each=30 --workers=6`: 60 of 60.
- The new E2E test against an image built from `main`: 5 of 5 failed with "Cart (1)" instead of "Cart (4)".
- Six changes made to `cart-store.ts` to break it: five made unit tests fail. The sixth is finding 1.

**Checked in Chromium, with a script**

| Case | Result |
| --- | --- |
| Normal load, of the catalogue and of the cart page | one read, no note |
| Note that is old, damaged, empty or in the future | one read, and the note is removed |
| Recent note that never comes true (tab closed, crash, unknown quantity) | the first load waits 5.1 s with 20 reads; the next one reads once |
| Cart gone (404), or no cart id | no wait, and the note is removed |
| Another tab set 7 copies while the note says 4 | the first load waits 5.1 s and shows 7; the next one reads once |
| Quantity or removal held for 1.2 s, then a link | the right count after 1.4 s; on `main` the old count stays |
| Tab closed right after the change | the change is saved and the new tab counts it |
| Change that takes 7 s | the old cart after 5.1 s, the right one on the next load |
| Page restored from the back/forward cache, change delayed by 0, 1.5 and 7 s | right after 0 and 1.5 s. With 7 s the header kept the old count while the change was on its way; the script stopped there |
| Storage blocked | the catalogue works as on `main` |
| Storage that refuses writes | the change is not sent and the page says so |

`keepalive`: MDN says that the request is not aborted when its page is unloaded, that methods other than `POST` are allowed, and that bodies are limited to 64 KiB. The comment in `client.ts` agrees, and the bodies here are a few bytes.

**Findings, none blocking**
1. Optional: the tests take the 5 seconds from `SENT_CHANGE_LIMIT_MS`, so raising it to 60 seconds leaves all 47 tests of the store green. Writing `5_500` in `stops waiting for a change that never arrives…` would pin the "short, bounded time" of the criterion.
2. Nit: the header of `cart.spec.ts` does not name the new risk, nor that only a browser delivers a request whose page is gone. The comment of the test does.
3. FYI: the wait is in the queue of the store, so an add or a change made on the next page is sent only when the wait ends, after 5 seconds at most. Until then the browser asks before leaving. It is a limit that the handoff does not list.

**Size and limits:** the note, its time limit and `keepalive` are each needed, and the pages did not change. The limits on the card are acceptable: each costs at most one wait of 5 seconds or an old count until the next load, never a lost change or a cart that the server did not send. `docs/traceability.md` is right, and I agree that no ADR is needed.

**Skill record of the worker:** complete, with evidence, and it covers the type of change.

**Skills used:** `code-review-and-quality`, `review-test-pr`, `test-driven-development`, `source-driven-development`, `playwright-best-practices`, `frontend-ui-engineering`.

**Cleaned up:** the Compose project `r75`, its volume and its two images.
