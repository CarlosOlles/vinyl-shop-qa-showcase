# Task 77: Pin the limit of the cart wait

**Priority:** LOW

[tag:phase-3] [tag:test] [tag:XS]

**Description:** Two findings of the review of Task 75 that did not block it. The owner asked for both on 2026-12-24.

1. After a page is left with a change on its way, the next one waits up to 5 seconds to see it. The tests take that limit from the constant of the shop, so raising it to 60 seconds left all of them green.
2. The header of `cart.spec.ts` does not name the risk that Task 75 added, nor why it needs a browser.

**Acceptance criteria:**
- [x] A test fails when the limit is raised to 60 seconds. It was seen failing, and the code of the shop does not change.
- [x] The header of `cart.spec.ts` names the risk and the reason for the layer.

**Verification:**
- [x] `npm --prefix frontend test`, and lint and type check in `frontend` and `e2e`, pass.
- [x] `node .github/scripts/traceability-check.mjs` passes.
- [ ] `pr-gate` is green.

**Dependencies:** 75

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/state/cart-store.test.ts`, `e2e/tests/cart.spec.ts`

**Estimated scope:** XS

## Handoff (2026-12-24, round 1)

- **Test:** `stops waiting for a change that never arrives and shows the cart of the shop` now moves the clock 5.5 seconds, written out, and checks that the cart is already shown. No new test: the case was the same.
- **Seen failing:** with `SENT_CHANGE_LIMIT_MS = 60_000`, only this test fails (1 of 47 in the file): `expected undefined to deeply equal [ [ 1, 1 ] ]`. The constant was restored.
- **Checks:** frontend 217 of 217; lint and type check pass in both projects; the traceability check passes. The Playwright tests were not run locally, because only a comment changes there.
- **Limit:** a lower limit is not pinned here. Other tests need at least 1 second.
- **Skills used:** `test-driven-development` (the test was seen failing before it was accepted).
