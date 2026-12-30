# Task 133: SonarCloud sees the tests of CartTest

**Priority:** MEDIUM

[tag:quality] [tag:test] [tag:XS]

**Description:** SonarCloud has one open issue, a blocker of rule `java:S2187` in `CartTest`: "Add some tests to this class" ([issue](https://sonarcloud.io/project/issues?id=CarlosOlles_vinyl-shop-qa-showcase&open=AaKD-ZsqCqFG7R9c61zC)). It is a false positive: the class has many tests, and they all run.

**Cause:** every test of `CartTest` is inside a `@Nested` class. The [rule](https://github.com/SonarSource/sonar-java/blob/master/java-checks/src/main/java/org/sonar/java/checks/tests/NoTestInTestClassCheck.java) looks inside a nested class only when it can resolve `org.junit.jupiter.api.Nested`. The project uses SonarCloud's automatic analysis (no workflow runs a scanner), which does not have the JUnit library, so the rule sees only the helper methods of `CartTest`. A `@Test` directly in the class is enough: the rule accepts an annotation that it cannot resolve. This comes from reading the rule; only the analysis after the merge proves it. `CartTest` is the only test class of the repository with all its tests in `@Nested` classes.

**Decision (owner, 2026-12-30):** move `newCartIsEmptyWithZeroTotal` from `Adding` to the top level of `CartTest`. An empty cart is not about adding. Not chosen: `@SuppressWarnings` (rule F4 of `CONSTRAINTS.md`), and marking the issue as a false positive in SonarCloud.

**Acceptance criteria:**
- [ ] `newCartIsEmptyWithZeroTotal` is directly in `CartTest`, with the same name, body and assertions.
- [ ] A short comment says why at least one test stays outside the `@Nested` classes.
- [ ] No other test, no production code and no Sonar setting changes, and no suppression is added.
- [ ] `docs/test-strategy.md` says in one or two sentences that a test class with `@Nested` classes keeps at least one direct test, and why (Documenter).

**Verification:**
- [ ] `./gradlew :app:test --tests '*CartTest'` passes, with the same number of `CartTest` tests before and after, none skipped.
- [ ] `node .github/scripts/traceability-check.mjs` passes.
- [ ] `pr-gate` is green.

After the merge, outside this card: the analysis of `main` closes the issue. If it stays open, the cause above is wrong.

**Dependencies:** None

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/test/java/io/github/carlosolles/vinylshop/domain/CartTest.java`
- `docs/test-strategy.md`
- `tasks/plan.md` (line of 133)

**Estimated scope:** XS
