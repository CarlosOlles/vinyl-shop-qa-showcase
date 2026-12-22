## Review round 2: APPROVED

Reviewed at `e275dd6` (PR 63). All five findings of round 1 are fixed, and there are no new ones.

- **Breaking rules on purpose:** I repeated the seven changes that no test caught in round 1, and all are caught now, including findings 1 and 2. Five more are caught too: `aria-busy` left on the catalogue and on the record page, the "Add to cart" error style never set, an older success being shown, and the double-click guard removed. That completes acceptance criterion 4, now ticked.
- **Tests** (scratch copy of `e275dd6`, after `npm ci`): `npm test -- --coverage` 172 of 172, 97.26% of lines (534 of 549). `run lint` and `run typecheck` pass. `./gradlew build` was not run locally; it passed in CI, and `pr-gate` is green on `e275dd6`. The Playwright tests were not run.
- **Diff since `7a92be9`:** only tests, test support, one paragraph of the strategy and this card. No production code, threshold or exclusion changed, and no assertion was weakened.
- **Documentation:** the "Overlap" paragraph and the header of `cart.dom.test.ts` now say that the lasting error is tested in both layers, which matches `e2e/tests/cart.spec.ts`.

**Skills used in the review:** `test-driven-development`, `code-review-and-quality`.

---

## Review round 1: CHANGES_REQUESTED

Reviewed at `63ed8f1` (PR 63). No production code changes, and the production code is correct. Two rules of the cart page can still be broken with every test green, and the first is one that acceptance criterion 4 names. Both need only a short test in `frontend/src/pages/cart.dom.test.ts`.

### Required

1. **"Only the latest cart change being shown" is not pinned when the older change fails** (`frontend/src/pages/cart.ts`, `catch` of `change`). Replacing `if (thisChange === latestChange) showCart(cartStore.lastConfirmed());` with an unconditional `showCart(...)` leaves 170 of 170 green. The shopper would notice: change 1 to 2 to 3 quickly, the change to 2 fails, and the field jumps back to 1 while 3 is still on its way. The existing test covers only an older change that succeeds.
   - Fix: a test with two overlapping changes to the same line, where the first answers `problem(500, ...)` and the second is `held`. While the second waits, the field must still show 3.
   - I ran this as a probe: it passes on the current code and fails with the rule broken (`expected '1' to be '3'`).
   - No Playwright test asserts that intermediate state. `cart.spec.ts` checks only the final one.
2. **Nothing checks that a new change clears the previous error** (`cart.ts`, `notify('')` at the start of `change`). Removing it leaves every test green, in jsdom and by reading `cart.spec.ts`. The error would then stay for good and hide every later success, because a success is announced only when the notice has no `error` class.
   - Fix: a test where one change fails, its error is shown, and a later change succeeds; the notice must then show the success message.
   - Also run as a probe: it passes now and fails with the line removed.

### Optional

3. **Filter form:** removing `event.preventDefault()` survives. jsdom does not submit forms, so "applies nothing" for a year that is not valid is checked only through `location.assign`. Asserting that the `submit` event has `defaultPrevented` closes it.
4. **Smaller breaks that also survive:** the `error` class on the cart notice and on the "Add to cart" status, and `aria-busy` left on after the cart loads.
5. **"The error of a failed change stays when a later one succeeds"** was left to Playwright on purpose. The reason is documented, so it is accepted. The test for finding 1 could assert it in one more line, on the pull request instead of at night. If it does, update the "Overlap" paragraph of `docs/test-strategy.md`, which says that the rule is only in Playwright.

### Verified

- **Tests** (scratch copy of `63ed8f1`, after `npm ci`): `npm test -- --coverage` 170 of 170, 97.26% of lines (534 of 549). `run lint` and `run typecheck` pass. `npm audit --audit-level=high`: 0 vulnerabilities.
- **`./gradlew build`** was not run locally. It passed in CI (`build-and-smoke`), and `pr-gate` is green on `63ed8f1`. The Playwright tests were not run; only comments changed there.
- **Breaking rules on purpose:** 27 changes, 20 caught. Caught: the double-click guard (removed, and extended to the keyboard), an older success being shown, "Try again" without the load or without the focus on all three pages, the focus after Remove, and overwriting a quantity being typed. Not caught: findings 1 to 4 (six changes) and the one in point 5.
- **Gate:** it fails with the threshold at 98; at 80 without the DOM tests (33.69%); and at 80 with an untested 200-line file added (71.2%), so files that no test imports do count. No exclusions, ignore comments, suppressions or skipped tests.
- **Documentation:** Vitest's pages on the environment and on coverage support the jsdom reason and the need for `coverage.include`. The strategy, commands and headers match the code, and the figures are right.
- **Scope:** only owned paths. The new packages come from the npm registry with permissive licences.
- **Worker's skill record:** present, with evidence, and it covers the change type.

**Skills used in the review:** `test-driven-development`, `source-driven-development`, `documentation-and-adrs`, `code-review-and-quality`.

---

# Task 47: Frontend coverage with an emulated DOM

**Priority:** HIGH

[tag:phase-1] [tag:quality] [tag:frontend] [tag:M]

**Description:** `CONSTRAINTS.md` asks for at least 80% line coverage in `frontend/src`. Task 33 measured 33.7% (185 of 549 lines): the logic modules are at 99.4%, but the code that builds the pages and reacts to events is at 1.4%, because the unit tests run in Node without a DOM. Test that wiring in Vitest with an emulated DOM and turn on the coverage gate. Split from Task 33 by the owner's decision of 2026-12-22 (option A); it must land before C5, and Task 34 puts the check on pull requests.

**Acceptance criteria:**
- [x] Vitest runs the page tests with an emulated DOM (jsdom or happy-dom; the choice and its reason are recorded). Tests that need no DOM keep running in plain Node.
- [x] `npm --prefix frontend test -- --coverage` enforces at least 80% of lines, counting every file in `frontend/src`. The threshold is not lowered and no page file is excluded to reach it; any exclusion of test-only support code is justified in a comment.
- [x] The tests check behaviour a user can notice (what is shown, what is sent to the API, where the focus goes), not lines for their own sake. They include the rules of the wiring: a double click on Remove, only the latest cart change being shown, and errors with "Try again".
- [x] Breaking each of those rules on purpose makes a test fail.
- [x] `docs/test-strategy.md` says what the emulated DOM covers, what it cannot prove (layout, real focus and browser navigation) and what stays in Playwright. Cases already covered by Playwright are not copied without a reason.
- [x] Every new test file has its documentation header.

**Verification:**
- [x] `npm --prefix frontend test -- --coverage` passes, and fails when the threshold is temporarily raised above the result.
- [x] `npm --prefix frontend run lint`, `run typecheck` and `./gradlew build` pass.

**Dependencies:** 13, 24, 25, 26, 27, 33

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/vitest.config.ts`, `frontend/package.json`, `frontend/package-lock.json`
- `frontend/src/**/*.test.ts`
- `docs/test-strategy.md`, `CLAUDE.md` (Commands)

**Estimated scope:** Medium

## Handoff (ready for review)

**Done.** 36 tests in six new `*.dom.test.ts` files run the pages, the filter form, the "Add to cart" button and the header in jsdom. The 80% line gate is on, with nothing excluded. No production code changed and no bug was found.

**Results**

- `npm --prefix frontend test -- --coverage`: 172 of 172 passed (136 before), **97.26% of lines (534 of 549)**, up from 33.7%. Of the 15 lines left, 14 are Pact support code and 1 is the missing `#app` error.
- With the threshold at 98 it fails: "Coverage for lines (97.26%) does not meet global threshold (98%)". Restored to 80.
- `npm test` run five more times in round 1: 170 of 170 each time.
- `run lint` and `run typecheck` pass. `./gradlew build` passed locally in round 1; round 2 changed only tests and documents, and leaves it to CI.
- **Breaking the rules on purpose:** 28 changes in round 1 and 10 in round 2 to the production code, one at a time, each undone afterwards. Every one made at least one test fail. They include the double-click guard (removed, and extended to keyboard clicks), showing an older answer, "Try again" without the load or without the focus on all three pages, overwriting a quantity being typed, and `innerHTML` instead of `textContent`.

**Round 2, answers to the review**

1. Fixed: "says that an older change failed without undoing the latest one". With the rule broken it fails.
2. Fixed: "replaces the error of a failed change when a new change works". With `notify('')` removed it fails.
3. Fixed: the filter tests check that an invalid form is not left to the browser, which would load the page again.
4. Fixed: tests check the error style on the cart notice and the "Add to cart" status, and that `aria-busy` is gone on all three pages.
5. Fixed: the test of point 1 also checks that the error stays. The "Overlap" paragraph of the strategy is updated.

The 10 breaks of round 2 cover each of these points, `aria-busy` once per page. No production code changed.

**Files.** `frontend/vitest.config.ts`, `package.json`, `package-lock.json`, `tsconfig.json`; `frontend/test-support/` (new); the six new test files; one header line in five existing tests, which said the wiring was only checked in a browser; `docs/test-strategy.md`; `CLAUDE.md`; the header comments of `e2e/tests/filters.spec.ts` and `e2e/tests/try-again.spec.ts` (added by the orchestrator), which said that unit tests cannot load DOM code. Both specs still prove something jsdom cannot. Comments only: `npm --prefix e2e run lint` passes; the Playwright tests were not run.

**Decisions**

- jsdom 31.3.0, not happy-dom: Vitest's guide says happy-dom is faster but lacks some APIs. The reason is in the configuration and the strategy.
- A third Vitest project, `dom`, chosen by file name. The other tests stay in plain Node, and `npm test` runs both.
- Test support is in `frontend/test-support/`, outside `src/`, so it needs no coverage exclusion and does not raise the number.
- Only `fetch` is faked. `location` is also replaced in the filter tests, because jsdom does not navigate.

**Skills used**

- `test-driven-development`: the code already existed, so the tests passed at first; each rule was then broken to see its test fail (28 changes, and 10 more in round 2, where it was invoked again).
- `incremental-implementation`: configuration, support and cart page first, run and linted; then the other pages and components.
- `source-driven-development`: Vitest's environment and coverage pages, the jsdom README and the happy-dom wiki read before choosing and configuring.
- `documentation-and-adrs`: strategy section and commands. No ADR: the choice is one line of configuration and cheap to reverse.

Considered and skipped: `frontend-ui-engineering` and `fixing-accessibility` (no UI change).

**Remaining, outside this task's paths**

- `CONSTRAINTS.md` (owner only) still says that Task 33 wires in the frontend coverage.
- Task 34 has to run the coverage command on pull requests.

**PR.** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/63
