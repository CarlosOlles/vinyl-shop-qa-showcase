# Task 43: Test pyramid report per layer

**Priority:** LOW

[tag:phase-1] [tag:reporting] [tag:M]

**Description:** Owner request (2026-12-17). The repository should show, at any time, how many tests exist in each layer of the pyramid, without anyone counting them by hand. A hand-written count in a document is out of date after the next PR, so the numbers come from the test reports the build already produces: JUnit XML from `:app` and `:api-tests`, Vitest results from `frontend/`, and later Playwright and Pact results. The output is a small custom HTML report: the pyramid with tests and test cases per layer, and pass/fail/skipped per layer for that run. It can also be combined with the Allure report (Task 36).

This differs from the per-layer job summary in Tasks 34 and 35. Those report one run's outcome in the Actions UI. This report documents the shape of the pyramid as a page a reviewer can open. Both should read the same parsed data, so reuse the `.github/scripts/test-summary.*` parser from Task 34 rather than writing a second one.

Snapshot taken on 2026-12-17 when the task was created, for comparison with the first report. It counts test methods; parameterised tests run more cases, and `:app` ran 176 cases.

| Layer | Methods |
|---|---|
| Unit (no Spring context) | 27 |
| Integration slice, web (`@WebMvcTest`) | 38 |
| Integration slice, data (`@DataJpaTest` + Testcontainers) | 31 |
| Service / application integration (`@SpringBootTest` + Testcontainers) | 28 |
| Frontend unit (Vitest) | 3 |
| Contract (Pact, `openapi-diff`) | 0 |
| API E2E (REST Assured smoke) | 3 |
| UI E2E (Playwright) | 0 |

**Acceptance criteria:**
- [ ] Each test is assigned to exactly one pyramid layer by a documented rule that does not depend on a hand-kept list. For example, JUnit `@Tag`s per layer, the annotations the class uses (`@WebMvcTest`, `@DataJpaTest`, `@SpringBootTest`), or the source set, module or suite it runs in. The rule is in `docs/test-strategy.md`, and a test that matches no layer fails the report instead of being silently dropped.
- [ ] A script (reusing or extending Task 34's `test-summary` parser) reads the reports of every layer that exists and writes a self-contained HTML page (no external assets). The page shows the pyramid with tests and executed cases per layer, plus passed/failed/skipped per layer, the commit and the date.
- [ ] CI generates the page from the nightly run (Task 35) and uploads it as an artifact. Once Task 36 publishes Allure on GitHub Pages, the page is published next to it and links to it (or is added to it as an extra tab or widget, if Allure supports that cleanly; check the Allure docs first).
- [ ] The README links to the published page instead of quoting numbers that go stale.
- [ ] The script has its own tests with small fixture reports (TSDoc/Javadoc header per CLAUDE.md), including a layer with zero tests and a skipped test.
- [ ] The script and the workflow step are commented (why, not what), as CLAUDE.md requires.

**Verification:**
- [ ] Running the script locally on fresh reports from `./gradlew build`, `:api-tests:apiRegressionTest` and `npm --prefix frontend test` produces the page. Its per-layer counts match the reports, and are checked against the snapshot above plus tests added since.
- [ ] A nightly run shows the page as an artifact (and on Pages once Task 36 is done).
- [ ] `pr-gate` is green on the task PR.

**Dependencies:** 34 (shared test-summary parser), 35 (nightly run that produces every layer's reports). Task 36 is optional: publish to Pages only if it is done.

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/scripts/test-summary.*` (extended) or a new `.github/scripts/test-pyramid-report.*`
- `.github/workflows/nightly.yml`
- `docs/test-strategy.md` (layer rule)
- `README.md` (link)

**Estimated scope:** Medium
