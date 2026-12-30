# Task 133: SonarCloud sees the tests of CartTest

**Priority:** MEDIUM

[tag:quality] [tag:test] [tag:XS]

**Description:** SonarCloud has one open issue, a blocker of rule `java:S2187` in `CartTest`: "Add some tests to this class" ([issue](https://sonarcloud.io/project/issues?id=CarlosOlles_vinyl-shop-qa-showcase&open=AaKD-ZsqCqFG7R9c61zC)). It is a false positive: the class has many tests, and they all run.

**Cause:** every test of `CartTest` is inside a `@Nested` class. The [rule](https://github.com/SonarSource/sonar-java/blob/master/java-checks/src/main/java/org/sonar/java/checks/tests/NoTestInTestClassCheck.java) looks inside a nested class only when it can resolve `org.junit.jupiter.api.Nested`. The project uses SonarCloud's automatic analysis (no workflow runs a scanner), which does not have the JUnit library, so the rule sees only the helper methods of `CartTest`. A `@Test` directly in the class is enough: the rule accepts an annotation that it cannot resolve. This comes from reading the rule; only the analysis after the merge proves it. `CartTest` is the only test class of the repository with all its tests in `@Nested` classes.

**Decision (owner, 2026-12-30):** move `newCartIsEmptyWithZeroTotal` from `Adding` to the top level of `CartTest`. An empty cart is not about adding. Not chosen: `@SuppressWarnings` (rule F4 of `CONSTRAINTS.md`), and marking the issue as a false positive in SonarCloud.

**Acceptance criteria:**
- [x] `newCartIsEmptyWithZeroTotal` is directly in `CartTest`, with the same name, body and assertions.
- [x] A short comment says why at least one test stays outside the `@Nested` classes.
- [x] No other test, no production code and no Sonar setting changes, and no suppression is added.
- [x] `docs/test-strategy.md` says in one or two sentences that a test class with `@Nested` classes keeps at least one direct test, and why (Documenter).

**Verification:**
- [x] `./gradlew :app:test --tests '*CartTest'` passes, with the same number of `CartTest` tests before and after, none skipped.
- [x] `node .github/scripts/traceability-check.mjs` passes.
- [x] `pr-gate` is green.

After the merge, outside this card: the analysis of `main` closes the issue. If it stays open, the cause above is wrong.

**Dependencies:** None

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/test/java/io/github/carlosolles/vinylshop/domain/CartTest.java`
- `docs/test-strategy.md`
- `tasks/plan.md` (line of 133)

**Estimated scope:** XS

## Handoff (Software Dev, round 1, 2026-12-30)

- **Change:** `newCartIsEmptyWithZeroTotal` moved from `Adding` to the top level of `CartTest`, only re-indented. A two-line comment above it gives the reason.
- **Files:** `CartTest.java` and this card.
- **Tests:** `./gradlew :app:test --tests '*CartTest'` ran 53 tests before and 53 after, 0 failed, 0 skipped. `Adding` went from 9 to 8 and the top level from 0 to 1. `traceability-check.mjs` passes.
- **Not run locally:** the other suites, because Docker was not running at launch. The pull request runs them.
- **Skills used:** `test-driven-development`: the same tests were run before and after the move; there is no red step, because no behaviour changes. `incremental-implementation`: one slice, nothing else touched.
- **Remaining:** `pr-gate`. The line of 133 in `tasks/plan.md` is not ticked yet: that goes with the move to `Done`. Whether SonarCloud closes the issue is only known after the merge.
- **PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/176

## Documentation notes (Documenter, round 1, 2026-12-30)

- **Files:** `docs/test-strategy.md` and this card. The body of the pull request no longer lists the note as pending.
- **Summary:** one sentence added to principle 8 ("Tests document themselves"): a test class with `@Nested` classes keeps at least one direct test, and why. It says the cause comes from reading the rule, because it is not proven yet.
- **Status impact:** the documentation criterion is met. `pr-gate` is still open.
- **Missing information:** whether SonarCloud closes the issue. If it stays open after the merge, that sentence and the comment in `CartTest` are wrong and need a correction.
- **Skills used:** `documentation-and-adrs`: its prose review kept the uncertainty of the cause in the sentence; no ADR, because no architectural decision was made.

## Review report (Reviewer, round 1, 2026-12-30): APPROVED

Reviewed commit: `5dd5625`, base `8898d76` (the current `main`).

**Findings:** none blocking.

- **Nit (not blocking):** the comment in `CartTest.java` states the cause as a fact, while `docs/test-strategy.md` says "we expect". It can stay: the source of the rule supports what the comment says. `isNested` needs to resolve `org.junit.jupiter.api.Nested`, and `isTestFieldOrMethod` accepts an annotation of unknown type. What is not proven is that SonarCloud's analysis behaves like that for this project. If the issue stays open after the merge, correct both texts.

**Checked:**

- **Acceptance criteria:** all met. The test has the same name, body and assertions; ignoring whitespace, only the `Adding` lines move and the comment is new. No production code, Sonar setting or suppression changes.
- **Scope:** only the owned paths change.
- **Tests, run by the reviewer:** `./gradlew :app:test --tests '*CartTest' --rerun`: 53 of 53 passed, 0 skipped (1 direct, 8 in `Adding`, 44 in the other nested classes). `traceability-check.mjs` passes.
- **Not run locally:** the other suites. They passed on the pull request, and `pr-gate` was green on `5dd5625`. The commit with this report starts a new run, which must be green before the merge.
- **Documentation:** the sentence in principle 8 is accurate and keeps the uncertainty. No ADR is needed. The only other Java test file that mentions `@Nested`, `NoDisabledTestsTest`, already has direct tests.
- **Worker's skill record:** present, with evidence. No red step is right here, because no behaviour changes.
- **Security and performance:** nothing in this change affects them.

**Still open, outside this card:** whether the analysis of `main` closes the SonarCloud issue.

**Skills used:** `code-review-and-quality`, `test-driven-development`, `documentation-and-adrs`, `review-test-pr` (0 blocking, 1 not blocking: the nit above).
