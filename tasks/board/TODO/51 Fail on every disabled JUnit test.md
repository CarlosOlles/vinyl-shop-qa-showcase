# Task 51: Fail on every disabled JUnit test

**Priority:** MEDIUM

[tag:phase-1] [tag:quality] [tag:ci] [tag:S]

**Description:** Rule F1 of `CONSTRAINTS.md` asks for 0 skipped tests, and since Task 34 the pipelines fail when a report contains one. The review of Task 43 found a hole: Gradle leaves a `@Disabled` `@ParameterizedTest` out of its XML report (checked with `CartTest`: `skipped="0"` and no `<testcase>`). Such a test can be switched off and every pipeline stays green. No test is disabled today. The frontend and `e2e/` have lint rules or reports that see it; this task closes the gap for JUnit.

**Acceptance criteria:**
- [ ] A disabled JUnit test fails the pull request pipeline and the nightly, whatever its kind: `@Test`, `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory`, a whole class or a `@Nested` class, and conditional annotations such as `@EnabledIf...` and `@DisabledOn...`.
- [ ] The check covers `:app` and `:api-tests`, names the class and the test, and needs no list kept by hand.
- [ ] The simplest reliable way is chosen (what JUnit itself reports at run time, or a check of the sources) and the reason is recorded in a comment and in `docs/test-strategy.md`.
- [ ] It is checked whether Vitest and Playwright have the same hole (a skipped `describe`, `it.each` or `test.each`); a hole found there is closed too or reported.
- [ ] The check has its own tests.

**Verification:**
- [ ] Each kind above is disabled once on purpose and the check fails; then it is reverted.
- [ ] `./gradlew build` and the pull request pipeline are green, with the same number of tests as before.

**Dependencies:** 34

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/build.gradle.kts`, `api-tests/build.gradle.kts` or `.github/scripts/`
- `docs/test-strategy.md`

**Estimated scope:** Small
