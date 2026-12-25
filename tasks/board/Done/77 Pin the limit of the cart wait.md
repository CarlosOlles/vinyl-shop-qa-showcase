## Review report (2026-12-24, round 2): APPROVED

Reviewed: `c00464b`, with `main` (`d94912a`) merged in. No open findings.

- **Finding 1 of round 1 is fixed.** The test now fails on both sides of the limit. Tried again with 1, 250, 1 000, 4 000 and 60 000 ms: each time only this test fails (1 of 47 in the file). The handoff of round 2 corrects the wrong "Limit" line.
- **No weaker assertion:** the exact value of the cart is still checked, and one check was added. The code of the shop does not change.
- **Scope:** only the owned paths differ from `main`. No secrets.
- **Commands:** `npm --prefix frontend test` 217 of 217; lint and type check pass in `frontend` and `e2e`; the traceability check passes. The Playwright tests were not run locally: only a comment changed.

**Skills used in the review:** `code-review-and-quality` (preloaded), `test-driven-development`; `review-test-pr` in round 1.

## Review report (2026-12-24, round 1): CHANGES_REQUESTED

Reviewed: `471327e`, clean working copy.

### Blocking

1. **The "Limit" line of the handoff is false, and it hides a gap in the test.** It says "a lower limit is not pinned here. Other tests need at least 1 second". No test needs that: with `SENT_CHANGE_LIMIT_MS` at 1, 100, 250 or 500 the whole frontend suite, contract tests included, stays green (231 of 231). In the late-save tests the change is saved before the first retry, at 250 ms, so one retry is enough for them. With a limit that short, a change that takes one second to save shows the old cart again, which is the bug of Task 75.
   - **Where:** `frontend/src/state/cart-store.test.ts`, `stops waiting for a change that never arrives...`, and the handoff below.
   - **Fix:** check in the same test that the page still waits shortly before the limit, and correct the handoff:
     ```ts
     await vi.advanceTimersByTimeAsync(4_500);
     expect(shown).toBeUndefined();
     await vi.advanceTimersByTimeAsync(1_000);

     expect(shown).toEqual([[1, 1]]);
     ```
     Tried in the review: 47 of 47 pass with 5 000; with 250, 1 000, 4 000 and 60 000 only this test fails. The comment above it should then give the reason for both sides.

### Checked and right

- **Acceptance criteria:** both are met. With 60 000 only this test fails, with the message in the handoff; 6 000 fails too. The code of the shop does not change.
- **No weaker assertion:** the same exact value is expected, and it must now arrive within 5.5 seconds. The clock is fake, so this is not a fixed wait.
- **Header of `cart.spec.ts`:** the risk and the reason for the layer match the test of Task 75.
- **Scope:** only the owned paths changed. No secrets.
- **Commands:** `npm --prefix frontend test` 217 of 217; lint and type check pass in `frontend` and `e2e`; the traceability check passes. The Playwright tests were not run: only a comment changed.
- **Skill record:** `test-driven-development` is listed, with a failure that was reproduced.
- **For the next round:** the branch is behind `main` and has to be updated before the merge.

**Skills used in the review:** `code-review-and-quality` (preloaded), `test-driven-development`, `review-test-pr` (it reported the same gap as not blocking; it blocks here because the card denies it).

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
- [x] `pr-gate` is green.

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

## Handoff (2026-12-24, round 2)

- **Finding 1, fixed as proposed:** the test now checks that no cart is shown 4.5 seconds after the change, and that the cart of the shop is shown one second later. Its comment gives the reason for both sides.
- **Correction:** the "Limit" line of round 1 was wrong. It was a guess that nobody had tried: no other test pins a lower limit.
- **Seen failing:** with a limit of 250, 1 000, 4 000 and 60 000 ms, only this test fails (1 of 47 in the file). The three short ones give `expected [ [ 1, 1 ] ] to be undefined`. The constant was restored.
- **Checks, with `main` merged in:** frontend 217 of 217; lint and type check pass in both projects; the traceability check passes. The Playwright tests were not run locally.
- **Skills used:** `test-driven-development`.
