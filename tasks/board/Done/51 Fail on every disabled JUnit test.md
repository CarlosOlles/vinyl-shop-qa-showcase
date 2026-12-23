## Review (round 1): APPROVED

Reviewed at `1f8f346`, up to date with `main`. No blocking finding. All experiments ran in a separate clone of that commit, on Windows.

### The conflict with Task 43: the worker is right

Gradle does write a disabled `@ParameterizedTest` to its XML report. Finding 4 of the review of Task 43 was wrong. With `@Disabled` on both parameterised tests of `CartTest` and the old results deleted first:

| Report | Before | After |
|---|---|---|
| `CartTest$Adding` | `tests="9" skipped="0"` | `tests="7" skipped="1"`, with a `<testcase>` for the method |
| `CartTest$ChangingAndRemoving` | `tests="8" skipped="0"` | `tests="7" skipped="1"`, with a `<testcase>` for the method |
| `CartTest$Total` | `tests="6" skipped="0"` | `tests="6" skipped="0"`, it has no parameterised test |

Why the other review saw something else is not proven. Reading `$Total.xml`, as the handoff suggests, would explain it.

### Optional

1. **No test connects the finder to the repository check.** If `findInRepository` drops what `find` returns, all 23 tests stay green and the check never fails again. A test with a `@TempDir` that holds one module with one disabled test, expecting its line in the result, would cover it. Not blocking: the connection is four lines, and it was seen working on real files in both modules.
2. **False positives by name.** Any call named `abort()` or `assumeSomething()` is reported, also on an object of our own: `new Job().abort()` and `new Job().assumeRole("x")` were. None exists today and the failure is loud, but "Limits" in `docs/test-strategy.md` mentions only what the check misses.
3. **Two more ways it does not see:** `throw new TestAbortedException()` and the method reference `Assumptions::abort`. Like the first two limits in the docs, they show as skipped when they run.

### Verified

- **Every kind, in both modules:** `@Test`, `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory`, a class, a `@Nested` class, `@EnabledIfEnvironmentVariable`, `@DisabledOnOs` for Windows and for Linux, and `assumeTrue(false)`. The check named all of them with class, file and line, and the method where there is one. The reports show all but `@DisabledOnOs(LINUX)`, which ran here: that is the gap the docs describe.
- **Pull requests, not only smoke tests:** `@Disabled` on one test of `CatalogueApiTest`, with nothing else changed, made an up-to-date `:app:test` run again and fail with its name. `pr.yml` runs `./gradlew build` without excluding `:app:test`, and the nightly runs `:app:test`. This was not tried with a real pull request.
- **No false match** in comments, strings, text blocks, `isDisabled()`, a record or enum constant called `Enabled`, or `@Enable...`.
- **Tests of the check:** six of seven deliberate changes to the finder made a test fail: no `Enabled`, no `Ignore`, no `abort`, `main` included, parse errors ignored, only `app` read. The seventh is point 1.
- **Size of the finder:** 178 lines, about half of them comments, imports and blank lines. Justified: a text search would be shorter, but the card asks for the name of the test, and a search would confuse strings with annotations, as in the check's own test. No new dependency, and reading the repository takes 0.4 s.
- **Playwright:** a temporary spec with `test.fixme`, `test.describe.fixme`, a conditional `test.fixme` and a conditional `test.skip` gave 4 lint errors. The Vitest variants were not repeated; the handoff has the evidence.
- **Docs and scope:** "Disabled tests" matches the behaviour, apart from point 2. Only owned paths changed; no secrets.
- **Skill record:** present, with evidence, and it covers the change type.

**Tests:** `./gradlew build`: successful; unit (backend) 139, integration 227, frontend 177, provider verification and OpenAPI export 15; 0 failed, 0 skipped. `npm --prefix e2e run lint`: passed. The API and UI suites were not run locally; the pull request runs their smoke tests.

**Skills used in the review:** code-review-and-quality, test-driven-development, code-simplification.

---

# Task 51: Fail on every disabled JUnit test

**Priority:** MEDIUM

[tag:phase-1] [tag:quality] [tag:ci] [tag:S]

**Description:** Rule F1 of `CONSTRAINTS.md` asks for 0 skipped tests, and since Task 34 the pipelines fail when a report contains one. The review of Task 43 found a hole: Gradle leaves a `@Disabled` `@ParameterizedTest` out of its XML report (checked with `CartTest`: `skipped="0"` and no `<testcase>`). Such a test can be switched off and every pipeline stays green. No test is disabled today. The frontend and `e2e/` have lint rules or reports that see it; this task closes the gap for JUnit.

> **Correction (2026-12-23):** the report does contain it. The gap is a different one; see "The premise" in the handoff.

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

**The premise of this card does not hold.** Gradle 9.9.4 with JUnit 6.1.3 does write a disabled `@ParameterizedTest` to its XML report. Evidence, with `@Disabled` on both parameterised tests of `CartTest` and `app/build/test-results/test` deleted first:

```
./gradlew :app:test --tests '*CartTest*'

TEST-...domain.CartTest$Adding.xml: tests="7" skipped="1"
  <testcase name="addingLessThanOneIsRejectedAndLeavesTheCartUnchanged(int)" classname="...CartTest$Adding" time="0.003">
    <skipped/>
TEST-...domain.CartTest$ChangingAndRemoving.xml: tests="7" skipped="1"
  <testcase name="changingTheQuantityBelowOneIsRejectedAndLeavesTheLineUnchanged(int)" classname="...CartTest$ChangingAndRemoving" time="0.009">
    <skipped/>
TEST-...domain.CartTest$Total.xml: tests="6" skipped="0"
```

The whole `./gradlew :app:test` gives the same reports. I also disabled one test of each kind on the card, and `test-summary.mjs` read all of them as skipped. I could not reproduce what finding 4 of Task 43 describes (`skipped="0"`, no `<testcase>`) and its card has no command to repeat. One possible cause, not confirmed: each `@Nested` class has its own file, and `$Total.xml` does say `skipped="0"`.

**The gap that does exist:** a report knows only the tests of its own run.
- Pull requests run only the smoke API tests, so a disabled regression API test was merged unseen and found by the nightly.
- `@DisabledOnOs(WINDOWS)` and similar conditions are never skipped on the Linux runners.
- `./gradlew build` was green with a disabled test; only `test-summary` in CI failed.

**Summary:** `NoDisabledTestsTest` (unit, in `:app:test`) reads the test sources of every Gradle module through `DisabledTestFinder`, which uses the JDK compiler's parser. It fails on `@Disabled*`, `@Enabled*`, `@Ignore` and assumptions, and names class, method, file and line. No workflow change was needed: `pr.yml` (`./gradlew build`) and `nightly.yml` (`:app:test`) already run it.

**Files:**
- `app/src/test/java/io/github/carlosolles/vinylshop/support/DisabledTestFinder.java`, `NoDisabledTestsTest.java` (new)
- `app/build.gradle.kts`: test sources of all modules as input of `:app:test` (otherwise it stays up to date when only `api-tests` changes), and full assertion messages in the log (otherwise the names are only in the HTML report)
- `docs/test-strategy.md`: new section "Disabled tests"
- `e2e/eslint.config.js`: the lint also rejects `fixme`

**Decisions:**
- Sources instead of a JUnit listener: a listener has the same gap as the reports. The JDK parser instead of a text search: no false matches in comments and strings, and it gives the class and method.
- The parser gets an empty classpath: with the default one, each file took 0.3 s (12 s in total, now 0.4 s).
- `api-tests/build.gradle.kts` needed no change: one test reads both modules.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/73 (main merged in, with Tasks 43 and 50; the build was repeated after it). All checks green, including `pr-gate`: [run 51245750352](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51245750352)

**Tests and results:**
- Red first: 21 of 23 failed against an empty finder. Green: 23 of 23.
- Each kind disabled on purpose, then reverted: `@Test`, `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory`, a class, a `@Nested` class, `@EnabledIfEnvironmentVariable`, `@DisabledOnOs(LINUX)` (which ran and passed here, so the reports show nothing) and `assumeTrue(false)`: all reported. Also one test in `api-tests` and one in `app/src/openApiDiff`: `:app:test` ran again and failed with the name.
- `./gradlew build`: successful. Unit (backend) 139, which includes the 23 new ones; integration 227; frontend 177; provider verification and OpenAPI export 15; 0 skipped.

**Playwright: one hole, closed.** The report shows every skipped test, but pull requests run only `@smoke`, and the lint accepted `fixme`. Now `playwright/no-skipped-test` has `disallowFixme: true` ([docs](https://github.com/mskelton/eslint-plugin-playwright/blob/main/docs/rules/no-skipped-test.md); the option is in the installed 2.12.3). Proved with a temporary spec with `test.fixme`, `test.describe.fixme`, a conditional `test.skip`, a conditional `test.fixme` and `testInfo.fixme`: 1 error before (the `skip`), 5 after. Removed; `npm --prefix e2e run lint` passes.

**Vitest: no hole.** The frontend lint has no rule for skipped tests, but pull requests run every Vitest test and the report shows each skipped one, so `test-summary` fails. Checked in `unit` and `dom` through `:app:frontendTest`: `skipIf`, `runIf`, `skipIf().each`, `todo`, and `describe` with `skipIf`, `runIf` and `todo`; earlier also `skip`, `skip.each`, `describe.skip`, `describe.skip.each` and `ctx.skip()`. Only a `describe.todo` without a body leaves no trace, and it contains no test. The `pact` project was not tried separately; it uses the same reporter.

**Remaining issues:**
- Limits of the check (own `ExecutionCondition`, `disabledWithoutDocker`, a removed `@Test`) are listed in the docs.

**Skills used:**
- test-driven-development: `NoDisabledTestsTest` written and seen failing before `DisabledTestFinder`.
- source-driven-development: JDK 25 `JavacTask` and `TreePathScanner`, JUnit 6.1.3 conditions and the Playwright lint rule read in their official docs; links in the code.
- incremental-implementation: finder, then Gradle input, then log output, each verified on its own.
- ci-cd-and-automation: confirmed that both pipelines already run the check; no new step.
- documentation-and-adrs: section "Disabled tests" with the reason, the rejected option and the limits.
- Skipped: debugging-and-error-recovery (no unexpected failure), constraint-driven-development (`CONSTRAINTS.md` is not changed).
