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

**Done.** 34 tests in six new `*.dom.test.ts` files run the pages, the filter form, the "Add to cart" button and the header in jsdom. The 80% line gate is on, with nothing excluded. No production code changed and no bug was found.

**Results**

- `npm --prefix frontend test -- --coverage`: 170 of 170 passed (136 before), **97.26% of lines (534 of 549)**, up from 33.7%. Of the 15 lines left, 14 are Pact support code and 1 is the missing `#app` error.
- With the threshold at 98 it fails: "Coverage for lines (97.26%) does not meet global threshold (98%)". Restored to 80.
- `npm test` run five more times: 170 of 170 each time.
- `run lint`, `run typecheck` and `./gradlew build` pass.
- **Breaking the rules on purpose:** 28 changes to the production code, one at a time, each undone afterwards. Every one made at least one test fail. They include the double-click guard (removed, and extended to keyboard clicks), showing an older answer, "Try again" without the load or without the focus on all three pages, overwriting a quantity being typed, and `innerHTML` instead of `textContent`.

**Files.** `frontend/vitest.config.ts`, `package.json`, `package-lock.json`, `tsconfig.json`; `frontend/test-support/` (new); the six new test files; one header line in five existing tests, which said the wiring was only checked in a browser; `docs/test-strategy.md`; `CLAUDE.md`; the header comments of `e2e/tests/filters.spec.ts` and `e2e/tests/try-again.spec.ts` (added by the orchestrator), which said that unit tests cannot load DOM code. Both specs still prove something jsdom cannot. Comments only: `npm --prefix e2e run lint` passes; the Playwright tests were not run.

**Decisions**

- jsdom 31.3.0, not happy-dom: Vitest's guide says happy-dom is faster but lacks some APIs. The reason is in the configuration and the strategy.
- A third Vitest project, `dom`, chosen by file name. The other tests stay in plain Node, and `npm test` runs both.
- Test support is in `frontend/test-support/`, outside `src/`, so it needs no coverage exclusion and does not raise the number.
- Only `fetch` is faked. `location` is also replaced in the filter tests, because jsdom does not navigate.
- "The error of a failed change stays when a later one succeeds" was not copied: `e2e/tests/cart.spec.ts` covers it, but only at night.

**Skills used**

- `test-driven-development`: the code already existed, so the tests passed at first; each rule was then broken to see its test fail (28 changes).
- `incremental-implementation`: configuration, support and cart page first, run and linted; then the other pages and components.
- `source-driven-development`: Vitest's environment and coverage pages, the jsdom README and the happy-dom wiki read before choosing and configuring.
- `documentation-and-adrs`: strategy section and commands. No ADR: the choice is one line of configuration and cheap to reverse.

Considered and skipped: `frontend-ui-engineering` and `fixing-accessibility` (no UI change).

**Remaining, outside this task's paths**

- `CONSTRAINTS.md` (owner only) still says that Task 33 wires in the frontend coverage.
- Task 34 has to run the coverage command on pull requests.

**PR.** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/63
