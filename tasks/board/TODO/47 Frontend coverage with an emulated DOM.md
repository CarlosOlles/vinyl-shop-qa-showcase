# Task 47: Frontend coverage with an emulated DOM

**Priority:** HIGH

[tag:phase-1] [tag:quality] [tag:frontend] [tag:M]

**Description:** `CONSTRAINTS.md` asks for at least 80% line coverage in `frontend/src`. Task 33 measured 33.7% (185 of 549 lines): the logic modules are at 99.4%, but the code that builds the pages and reacts to events is at 1.4%, because the unit tests run in Node without a DOM. Test that wiring in Vitest with an emulated DOM and turn on the coverage gate. Split from Task 33 by the owner's decision of 2026-12-22 (option A); it must land before C5, and Task 34 puts the check on pull requests.

**Acceptance criteria:**
- [ ] Vitest runs the page tests with an emulated DOM (jsdom or happy-dom; the choice and its reason are recorded). Tests that need no DOM keep running in plain Node.
- [ ] `npm --prefix frontend test -- --coverage` enforces at least 80% of lines, counting every file in `frontend/src`. The threshold is not lowered and no page file is excluded to reach it; any exclusion of test-only support code is justified in a comment.
- [ ] The tests check behaviour a user can notice (what is shown, what is sent to the API, where the focus goes), not lines for their own sake. They include the rules of the wiring: a double click on Remove, only the latest cart change being shown, and errors with "Try again".
- [ ] Breaking each of those rules on purpose makes a test fail.
- [ ] `docs/test-strategy.md` says what the emulated DOM covers, what it cannot prove (layout, real focus and browser navigation) and what stays in Playwright. Cases already covered by Playwright are not copied without a reason.
- [ ] Every new test file has its documentation header.

**Verification:**
- [ ] `npm --prefix frontend test -- --coverage` passes, and fails when the threshold is temporarily raised above the result.
- [ ] `npm --prefix frontend run lint`, `run typecheck` and `./gradlew build` pass.

**Dependencies:** 13, 24, 25, 26, 27, 33

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/vitest.config.ts`, `frontend/package.json`, `frontend/package-lock.json`
- `frontend/src/**/*.test.ts`
- `docs/test-strategy.md`, `CLAUDE.md` (Commands)

**Estimated scope:** Medium
