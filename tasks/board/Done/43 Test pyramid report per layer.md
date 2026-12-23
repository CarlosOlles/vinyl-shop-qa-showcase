## Review (round 2): APPROVED

Reviewed at `25c6bd7`, then merged `main` with Task 50 (`894767d`, no conflicts). No blocking findings.

- **Finding 1 (whole file fails): fixed.** Repeated with real reports in a copy of the repository, the other reports being those of run 51241837372. The import failure in `cart.test.ts` was produced again with Vitest: the page is written and says "1 failed", in "Unit, frontend". For the `@BeforeAll` exception, the Gradle report from round 1 was reused: the page is written with the failure in "Unit, backend". Both pages still count 424 tests.
- **Finding 2 (changes that no test noticed): fixed.** All of them now make a test fail: no `count > cases` check, no `$Nested` removal, no `emptyReports` condition, no `attention` class. So do removing the new `!failed` condition and the `count === 0` check.
- **Finding 3: left as it is.** The reason given is sound, and the docs state the limit.
- **Finding 4: for its own card.** The handoff is right about the side effect: a `@Disabled` `@ParameterizedTest` can also make the script refuse the page when nothing failed. Rule F1 forbids skipped tests, so it does not block this task.
- **Docs:** "Tests and cases" in `docs/test-strategy.md` matches the behaviour.
- **Unchanged reports:** the reports of that nightly still give 424 tests and 603 cases.
- **Scope:** only owned paths changed.

**Tests:** `node --test .github/scripts/*.test.mjs` after the merge of `main`: 80 passed, 0 failed. The other suites were not run locally; `pr-gate` runs on the final head before the merge.

**Skills used in the review:** code-review-and-quality, test-driven-development.

---

## Review (round 1): CHANGES_REQUESTED

Reviewed at `8ddfb91`, up to date with `main`, `pr-gate` green. One blocking finding. Everything else asked for is in place.

### Blocking

**1. When a whole test file fails, there is no page, and the error names the wrong cause.** `countWritten()` in `.github/scripts/test-pyramid-report.mjs` throws when `count > cases`, on the assumption that "a test runs at least one case". That is false when a file fails before its tests start: the report then has one failed case for the whole file. Reproduced with the real tools, in a copy of the repository with the reports of run 51241837372:

- Vitest, an import that fails in `frontend/src/api/cart.test.ts`: `Error: src/api/cart.test.ts ran 1 cases, but 6 tests were found in its source`.
- Gradle, an exception in the `@BeforeAll` of `ApplicationConfigTest` (reported as one `initializationError`): `Error: ...ApplicationConfigTest ran 1 cases, but 2 tests were found in its source`.

`test-summary.mjs` reads the same Vitest report correctly and lists the failure. This contradicts the header of the script ("A failed or skipped test does not stop it"), the comment of the step in `nightly.yml` ("the page has to show failed and skipped tests") and the acceptance criterion on failed tests per layer. The page is lost on the nights it has something to show.

To fix:
- Do not reject `count > cases` when the file has a failed case. Keep rejecting it when nothing failed, and keep rejecting `count === 0`.
- Add tests for both: a file with several tests and one file-level failure gives a page with that failure; more tests than cases without a failure is still refused. Today no test covers `count > cases`: with that condition removed, the suite stays green.
- Update "Tests and cases" in `docs/test-strategy.md`. It only mentions a file with no recognised test, not this second reason to fail.

### Optional

2. Three more changes to the script leave its tests green. The first is the most useful to cover, because it protects the counts:
   - Grouping without removing `$Nested`: two `@Nested` classes in one file would count its tests twice. The fixture has only one.
   - `complete` without `emptyReports.length === 0`: a layer with one of its suites missing.
   - The `attention` class on failed, flaky and skipped numbers.
3. A composed annotation of our own whose name does not end in `Test` (say `@PostgresSlice`), used without a Spring or Testcontainers import, would count as a unit test. None exists today, and the docs do state the `@...Test` limit.

### FYI, not from this change

4. Gradle leaves a `@Disabled` `@ParameterizedTest` out of its XML report (checked with `CartTest`: `skipped="0"` and no `<testcase>`). So `test-summary`, the check for rule F1, does not see it, and the page counts the test but shows no skip. It deserves its own card.

### Verified

- **Test without a layer:** the script exits with 1 and writes no page. Removing the check for no layer, for two layers or for an unknown suite makes the tests fail.
- **Counts:** a separate count, written for this review, over the raw reports and sources of run 51241837372 gives the page's numbers for every JUnit and Vitest layer. The UI E2E cases (15) match the summary of the run; its test count was not recounted separately. Total on the page: 424 tests, 603 cases.
- **PR, nightly and Slack:** `pr.yml` and `slack-message.mjs` are unchanged. The PR and nightly summaries ran on this head with the expected layers. `notify-slack` passed without posting, because the webhook secret is not set, so a real Slack message was not seen.
- **HTML:** no text from the reports reaches the page, only fixed layer names, numbers, the commit, the date and links to this repository, so there is nothing to escape. No local path or secret in the published page.
- **Page:** artifact opened in Chromium at 1280 and 375 px, light and dark. No request besides the file and no horizontal overflow of the page. At 375 px the last columns of the table need scrolling; that area can be focused with the keyboard and has a name. Headings, list and table headers are correct. Not checked with a screen reader or axe.
- **Scope:** only owned paths changed.
- **Skill record:** present, with evidence for each skill, and it covers the change type.

**Tests:** `node --test .github/scripts/*.test.mjs`: 74 passed, 0 failed. The Gradle, API and UI suites were not run again in full; their results come from the nightly and the PR run on this head.

**Skills used in the review:** code-review-and-quality, test-driven-development, fixing-accessibility, ci-cd-and-automation, security-and-hardening.

---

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
- [x] Each test is assigned to exactly one pyramid layer by a documented rule that does not depend on a hand-kept list. For example, JUnit `@Tag`s per layer, the annotations the class uses (`@WebMvcTest`, `@DataJpaTest`, `@SpringBootTest`), or the source set, module or suite it runs in. The rule is in `docs/test-strategy.md`, and a test that matches no layer fails the report instead of being silently dropped.
- [x] A script (reusing or extending Task 34's `test-summary` parser) reads the reports of every layer that exists and writes a self-contained HTML page (no external assets). The page shows the pyramid with tests and executed cases per layer, plus passed/failed/skipped per layer, the commit and the date.
- [x] CI generates the page from the nightly run (Task 35) and uploads it as an artifact. Once Task 36 publishes Allure on GitHub Pages, the page is published next to it and links to it (or is added to it as an extra tab or widget, if Allure supports that cleanly; check the Allure docs first).
- [x] The README links to the published page instead of quoting numbers that go stale. (Until Task 36: it links to the nightly runs, where the page is an artifact.)
- [x] The script has its own tests with small fixture reports (TSDoc/Javadoc header per CLAUDE.md), including a layer with zero tests and a skipped test.
- [x] The script and the workflow step are commented (why, not what), as CLAUDE.md requires.

**Verification:**
- [x] Running the script locally on fresh reports from `./gradlew build`, `:api-tests:apiRegressionTest` and `npm --prefix frontend test` produces the page. Its per-layer counts match the reports, and are checked against the snapshot above plus tests added since.
- [x] A nightly run shows the page as an artifact (and on Pages once Task 36 is done).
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

## Handoff (round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/72

**Summary.** `.github/scripts/test-pyramid-report.mjs` writes `build/test-pyramid/index.html`: the pyramid with tests and cases per layer, a table with passed, failed, flaky and skipped, the commit and the date. The nightly runs it in the `test-summary` job, also after a failed test, and uploads it as the artifact `test-pyramid`. The page has no script and no external asset.

**Files.** New: `.github/scripts/test-pyramid-report.mjs` and its `.test.mjs`. Changed: `.github/scripts/test-summary.mjs` (exports `LAYERS` and `readJavaSource`, which also looks in `api-tests`; same behaviour), `.github/workflows/nightly.yml`, `docs/test-strategy.md`, `README.md`, `CLAUDE.md`.

**Tests and results.**
- `node --test .github/scripts/*.test.mjs`: 59 passed, 0 failed; 74 passed, 0 failed after merging `main` with Task 37.
- Local reports from `./gradlew build` (which includes `npm test`; some of its tasks were up to date), `:api-tests:apiRegressionTest` and the full Playwright suite: 424 tests, 603 cases, all passed. The cases per layer equal those of `test-summary`. The test counts of the integration and API layers were compared with a separate count of the annotations in the sources, and those of the frontend unit layer with a count of the `it()` calls: equal.
- Nightly on this branch through `workflow_dispatch`, so no temporary trigger was needed: https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51240622263 is green, and the downloaded page has the same numbers.
- Page opened in Chromium at 1024 and 320 px, light and dark: no request to the network, no horizontal overflow of the page. No local path or user name in it, apart from the links to this repository.

| Layer | Snapshot 2026-12-17 (methods) | Tests now | Cases now |
|---|---:|---:|---:|
| Unit, backend | 27 | 75 | 116 |
| Unit, frontend | 3 | 140 | 177 |
| Integration slice, web | 38 | 53 | 91 |
| Integration slice, data | 31 | 62 | 96 |
| Service integration | 28 | 36 | 40 |
| Contract | 0 | 16 | 29 |
| API E2E | 3 | 27 | 39 |
| UI E2E | 0 | 15 | 15 |

**Skills used.**
- test-driven-development: the test file was written first and seen failing before the script existed. One of its fixtures (an empty layer marked as complete) was corrected afterwards, because the script never produces that state.
- incremental-implementation: script first, then the workflow step, then the docs.
- frontend-ui-engineering: the page uses the colours of the shop and was checked at two widths.
- fixing-accessibility: native list and table with header cells, a scroll area reachable by keyboard, problems stated in words as well as colour.
- ci-cd-and-automation: the step was proved with a real nightly on the branch.
- documentation-and-adrs: the rule and its reasons are in the test strategy; no ADR, because no earlier decision changes.
- dataviz: one colour for all bars, checked with its validator in light and dark; every value is also in the table.

**Decisions.**
- The JUnit reports list cases and do not name the method of a parameterised one, so tests are counted in the sources of the files that ran. A file whose count cannot be right fails the report.
- A class with no Spring annotation counts as unit only without signs of a Spring context, a container or a base class.
- The page shows a layer without results as zero and says so. Failing the run for it stays with `test-summary`.

**What Task 36 must change.** Copy `build/test-pyramid/` next to the Allure report in the Pages site, add a link from the page to Allure (or add the page to Allure, after checking its docs), and point the README and the test strategy to the published address.

**Merge of `main`.** Task 37 landed during this task. Two conflicts, in `nightly.yml` and `docs/test-strategy.md`, were additions at the same place: both sides kept, and one comment in `nightly.yml` now names both users of the results.

**Remaining.**
- Only the nightly checks that every test has a layer. Adding the script to the PR pipeline would catch it earlier; `pr.yml` was not in the scope of this task.
- Not checked with a screen reader or axe.
- The local check ended with `docker compose down -v`, which deletes the local Compose database volume. It was not checked first whether that volume held carts from earlier manual use. Flyway creates the catalogue again on the next start.

## Handoff (round 2)

**Finding 1 (blocking): fixed.** More tests than cases no longer stops the report when the file has a failed case. It still does when nothing failed, and so does a file with no recognised test. "Tests and cases" in `docs/test-strategy.md` explains both.

**Finding 2 (optional): fixed.** Added tests for two `@Nested` classes in one file, for a layer with one suite missing and for the highlighted numbers. Each fails when its line in the script is broken on purpose.

**Finding 3 (optional): not changed.** No such annotation exists, and the documented rule already names the `@...Test` limit; guessing at other names would refuse valid unit tests.

**Finding 4 (FYI): not changed here,** the orchestrator is making a card. One effect to include in it: a file with a `@Disabled` `@ParameterizedTest` can have more tests than reported cases with nothing failed, and then the page is refused.

**Tests and results.**
- `node --test .github/scripts/*.test.mjs`: 80 passed, 0 failed. Before the fix, the three new tests for a file that fails as a whole failed with the errors in the review.
- With the real tools, in a copy of the repository outside the working folder: a broken import in `cart.test.ts` (Vitest) and an exception in `@BeforeAll` of `ApplicationConfigTest` (Gradle, `initializationError`). The other reports were those of nightly 51204347919. The page was written with 424 tests and 2 failed cases, one in each unit layer.
- The Gradle, API and UI suites were not run again in full: only the report script, its tests and the docs changed. No Compose command was run.

**Files.** `.github/scripts/test-pyramid-report.mjs`, its `.test.mjs`, `docs/test-strategy.md`.

**Skills used.** test-driven-development: the tests for finding 1 were seen failing before the fix.

**Correction to round 1.** `docker compose down -v` ran on the default project `vinyl-shop` and deleted the owner's local database volume. That should not have happened; a check like that needs its own Compose project name.
