# Task 75: Cart count is right after leaving the page quickly

**Priority:** MEDIUM

[tag:phase-3] [tag:bug] [tag:frontend] [tag:M]

**Description:** The shopper types a quantity in the cart and clicks a link at once. The change is sent while the page closes, and the next page can read the cart before the shop has finished saving. It then shows the old count until the next load. Found while testing Task 68; approved by the owner on 2026-12-24.

Measured in the review of Task 68, with six tests in parallel: 13 of 120 runs on `main` before that task, 7 of 120 after it. One at a time: 0 of 60. No change was lost in any run.

**Acceptance criteria:**
- [ ] When the shopper leaves a page with a change that was sent and has no answer yet, the next page ends up showing the cart with that change, in the header and in the cart, without a reload. This holds for a quantity, a removal and an add.
- [ ] If the change never reaches the shop or is refused, the next page stops waiting after a short, bounded time and shows the cart that the server has. It never shows a cart that the server did not send.
- [ ] A normal page load, with no such change, sends no extra request and is not slower.
- [ ] A change that is on its way when the page closes is still delivered by the browser (`keepalive`), or the card explains with the official documentation why that is not used.
- [ ] The bug has tests at the lowest layer that can catch it, seen failing before the fix. They force the order of events; they do not depend on a lucky race.
- [ ] A UI E2E test delays the saving of the change, clicks a link, and finds the new count in the header without opening the page again. It is seen failing without the fix.

**Verification:**
- [ ] `npm --prefix frontend test`, `run lint` and `run typecheck` pass in `frontend`, and lint and type check in `e2e`.
- [ ] Every Playwright test passes against the stack, and the new one passes with `--repeat-each=30` and several workers.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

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
