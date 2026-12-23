# Task 51: Fail on every disabled JUnit test

**Priority:** MEDIUM

[tag:phase-1] [tag:quality] [tag:ci] [tag:S]

**Description:** Rule F1 of `CONSTRAINTS.md` asks for 0 skipped tests, and since Task 34 the pipelines fail when a report contains one. The review of Task 43 found a hole: Gradle leaves a `@Disabled` `@ParameterizedTest` out of its XML report (checked with `CartTest`: `skipped="0"` and no `<testcase>`). Such a test can be switched off and every pipeline stays green. No test is disabled today. The frontend and `e2e/` have lint rules or reports that see it; this task closes the gap for JUnit.

**Acceptance criteria:**
- [x] A disabled JUnit test fails the pull request pipeline and the nightly, whatever its kind: `@Test`, `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory`, a whole class or a `@Nested` class, and conditional annotations such as `@EnabledIf...` and `@DisabledOn...`.
- [x] The check covers `:app` and `:api-tests`, names the class and the test, and needs no list kept by hand.
- [x] The simplest reliable way is chosen (what JUnit itself reports at run time, or a check of the sources) and the reason is recorded in a comment and in `docs/test-strategy.md`.
- [x] It is checked whether Vitest and Playwright have the same hole (a skipped `describe`, `it.each` or `test.each`); a hole found there is closed too or reported.
- [x] The check has its own tests.

**Verification:**
- [x] Each kind above is disabled once on purpose and the check fails; then it is reverted.
- [x] `./gradlew build` and the pull request pipeline are green, with the same number of tests as before.

**Dependencies:** 34

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/build.gradle.kts`, `api-tests/build.gradle.kts` or `.github/scripts/`
- `docs/test-strategy.md`

**Estimated scope:** Small

---

## Handoff (round 1, 2026-12-23)

**The premise of this card is not what I measured.** Gradle 9.9.4 with JUnit 6.1.3 does write a disabled `@ParameterizedTest` to its XML report. With `@Disabled` on `CartTest.Adding.addingLessThanOneIsRejectedAndLeavesTheCartUnchanged`, `TEST-...CartTest$Adding.xml` says `tests="7" skipped="1"` and has the `<testcase>` with `<skipped/>`. I also disabled one test of each kind on the card, and `test-summary.mjs` read all of them as skipped. I do not know why the review of Task 43 saw something else; `CartTest` writes one report per `@Nested` class, so another file may have been read. Finding 4 of Task 43 and the effect on its page should be checked again with this in mind.

**The gap that does exist:** a report knows only the tests of its own run.
- Pull requests run only the smoke API tests, so a disabled regression API test was merged unseen and found by the nightly.
- `@DisabledOnOs(WINDOWS)` and similar conditions are never skipped on the Linux runners.
- `./gradlew build` was green with a disabled test; only `test-summary` in CI failed.

**Summary:** `NoDisabledTestsTest` (unit, in `:app:test`) reads the test sources of every Gradle module through `DisabledTestFinder`, which uses the JDK compiler's parser. It fails on `@Disabled*`, `@Enabled*`, `@Ignore` and assumptions, and names class, method, file and line. No workflow change was needed: `pr.yml` (`./gradlew build`) and `nightly.yml` (`:app:test`) already run it.

**Files:**
- `app/src/test/java/io/github/carlosolles/vinylshop/support/DisabledTestFinder.java`, `NoDisabledTestsTest.java` (new)
- `app/build.gradle.kts`: test sources of all modules as input of `:app:test` (otherwise it stays up to date when only `api-tests` changes), and full assertion messages in the log (otherwise the names are only in the HTML report)
- `docs/test-strategy.md`: new section "Disabled tests"

**Decisions:**
- Sources instead of a JUnit listener: a listener has the same gap as the reports. The JDK parser instead of a text search: no false matches in comments and strings, and it gives the class and method.
- The parser gets an empty classpath: with the default one, each file took 0.3 s (12 s in total, now 0.4 s).
- `api-tests/build.gradle.kts` needed no change: one test reads both modules.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/73 (main merged in, with Tasks 43 and 50; the build was repeated after it). All checks green, including `pr-gate`: [run 51245750352](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51245750352)

**Tests and results:**
- Red first: 21 of 23 failed against an empty finder. Green: 23 of 23.
- Each kind disabled on purpose, then reverted: `@Test`, `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory`, a class, a `@Nested` class, `@EnabledIfEnvironmentVariable`, `@DisabledOnOs(LINUX)` (which ran and passed here, so the reports show nothing) and `assumeTrue(false)`: all reported. Also one test in `api-tests` and one in `app/src/openApiDiff`: `:app:test` ran again and failed with the name.
- `./gradlew build`: successful. Unit (backend) 139, which includes the 23 new ones; integration 227; frontend 177; provider verification and OpenAPI export 15; 0 skipped.

**Vitest and Playwright:** checked with `skip`, `skip.each`, `describe.skip`, `describe.skip.each`, `runIf`, `todo` and `ctx.skip()`, and with `test.skip`, `test.fixme`, `describe.skip`, `describe.fixme` and skips inside a test, a block and a hook. All appear as skipped in the reports.

**Remaining issues:**
- Hole in `e2e/` (reported, not closed: `e2e/eslint.config.js` is not in this task's paths). The lint does not reject `test.fixme` or `test.describe.fixme`, so a UI test outside `@smoke` can be merged with it and only the nightly fails. Fix: `'playwright/no-skipped-test': ['error', { disallowFixme: true }]` ([rule options](https://github.com/mskelton/eslint-plugin-playwright/blob/main/docs/rules/no-skipped-test.md)); then update the last sentence of "Disabled tests".
- Limits of the check (own `ExecutionCondition`, `disabledWithoutDocker`, a removed `@Test`) are listed in the docs.

**Skills used:**
- test-driven-development: `NoDisabledTestsTest` written and seen failing before `DisabledTestFinder`.
- source-driven-development: JDK 25 `JavacTask` and `TreePathScanner`, JUnit 6.1.3 conditions and the Playwright lint rule read in their official docs; links in the code.
- incremental-implementation: finder, then Gradle input, then log output, each verified on its own.
- ci-cd-and-automation: confirmed that both pipelines already run the check; no new step.
- documentation-and-adrs: section "Disabled tests" with the reason, the rejected option and the limits.
- Skipped: debugging-and-error-recovery (no unexpected failure), constraint-driven-development (`CONSTRAINTS.md` is not changed).
