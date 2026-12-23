# Task 36: Allure report on GitHub Pages

**Priority:** LOW

[tag:phase-1] [tag:reporting] [tag:human] [tag:M]

**Description:** One Allure report combining JUnit results (app + api-tests) and `allure-playwright`, with history and trends, published to GitHub Pages by the nightly.

**Acceptance criteria:**
- [ ] The owner enables GitHub Pages with "GitHub Actions" as the source (a repository setting, outward-facing: confirmed before it is changed).
- [x] Allure results produced by every layer; categories configured to separate product failures from test failures.
- [ ] History carried between runs (done, seen in two nightlies); report published to Pages (waits for the owner).
- [x] Playwright's native HTML report still uploaded as an artifact.

**Verification:**
- [ ] After a nightly run the Pages URL shows the report with history.

**Dependencies:** 35

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/nightly.yml`
- `app/build.gradle.kts`, `api-tests/build.gradle.kts`
- `e2e/playwright.config.ts`
- `allure/categories.json`
- GitHub settings (Pages)

**Estimated scope:** Medium

## Owner step: enable GitHub Pages

Not done, and nothing was deployed. After this PR is merged, this makes the report public at <https://carlosolles.github.io/vinyl-shop-qa-showcase/>:

```sh
gh api -X POST repos/CarlosOlles/vinyl-shop-qa-showcase/pages -f build_type=workflow
gh workflow run nightly.yml
```

Then `publish-report` must be green and the address must show the report. For a history of more than one run, wait for a second nightly on `main`. To turn it off again: `gh api -X DELETE repos/CarlosOlles/vinyl-shop-qa-showcase/pages`.

## Handoff (round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/74

**Summary.** Every layer writes Allure results. A new nightly job, `test-report`, builds one site from them: an entry page, the Allure report (categories, history of 30 runs) and the pyramid page of Task 43. It is the artifact `test-report`. `publish-report` deploys the same site to Pages. While Pages is off it is skipped, and a notice on the run says why. Slack links to the published report, or to the artifacts when there is none.

**Files.** New: `allure/` (configuration, `build-report.mjs` with its tests, README, own `package.json`). Changed: `nightly.yml`, both `build.gradle.kts`, `package.json`, lock file and `.prettierignore` of `frontend/` and `e2e/`, `docs/test-strategy.md`, `README.md`, `CLAUDE.md`. `gradle/libs.versions.toml` already had the Allure versions. `playwright.config.ts` did not change: the nightly adds the reporter on the command line, as it does with `json`.

**Tests and results**

- `npm --prefix allure test`: 13 of 13. `node --test .github/scripts/*.test.mjs`: 80 of 80. `actionlint` 1.7.12 on `nightly.yml`: clean. Lint and type check of `frontend/` and `e2e/`: clean.
- Local run of every suite, with its own Compose project (`t36`, removed afterwards): 603 results in Allure, the same as the 603 cases of `test-summary`.
- Nightlies on this branch: [51248274016](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51248274016) (603 tests, warned that there was no history) and [51248884913](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51248884913) (603 tests, two runs in the history). Both green, with `publish-report` skipped and the notice shown.
- Categories: checked locally with temporary Playwright tests that failed on purpose (an assertion, a timeout, a `TypeError`, a refused connection) and a flaky one. Each went to the expected category. They are not in the PR.
- Public content: the artifact of the first nightly has no runner path, no token name and no Google Analytics. The local report, with failed tests in it, had no user name, machine name or trace.
- The report opened in a browser under a subfolder, as on Pages: no request to another site.
- The Pages check was run with a fake `gh` for five cases: on, on from another branch, wrong source, off, and an API error (which fails the job).
- PR time: the PR run took 251 s; recent successful ones took 188 to 256 s, and one 614 s. PIT still kills 70 of 78 mutants and writes no Allure results.

**Not verified.** A real deployment, the download of the history from the published site, and the Slack link to the published report: all need Pages. No nightly with a failed test was run on GitHub.

**Decisions**

- Allure 3 (npm package `allure`) and not the Allure Gradle plugin in the catalog: one report for Java and Node results, and a history in one file. The plugin's entry in the catalog is still unused.
- History as an artifact that each nightly renews for 90 days, with the published site as second source and a warning when neither has it. `allure/README.md` has the reasons and the alternatives. There is no ADR, because `docs/adr/` was not in the scope of this task.
- Allure 3 adds Google Analytics to every report without an option to turn it off. The script removes it and fails if any is left.
- Playwright traces are not published; they stay in `reports-e2e`.

**Skills used**

- source-driven-development: the docs of Allure (configuration, history, adapters), GitHub Pages and its actions were read first. Two Allure pages returned 404, so the order of the categories was read in the installed package.
- test-driven-development: the tests of `build-report.mjs` failed before the script existed. One fixture lacked `fullName` and was corrected.
- ci-cd-and-automation: the jobs, and the two nightlies above.
- security-and-hardening: the token that publishes is in a job without npm packages, install scripts are off, and a history from a fork is ignored.
- incremental-implementation: adapters, then the script, then the workflow, then the docs.
- documentation-and-adrs: `allure/README.md` and the changed docs.

**Remaining, outside the owned files:** done in the addition below.

### Addition before review

- **Pull requests:** `pipeline-checks` runs the tests of `allure/`, so the nightly no longer does. There is no lint to run: like `.github/scripts`, `allure/` has none.
- **Dependencies:** `dependency-scan` includes `allure/package-lock.json` (0 findings), and Dependabot lists `/allure`.
- **Pyramid page:** the copy in the site links to the Allure report; the separate artifact `test-pyramid` does not, because the link would lead nowhere. `build-report.mjs` now writes that copy itself, so `test-report` no longer waits for `test-summary`. The test of the link was seen failing first.
- **Merged `main`** with Task 51, no conflicts.
- **Tests:** `node --test .github/scripts/*.test.mjs allure/*.test.mjs`: 94 of 94. `actionlint` clean. The results of the pipelines on the final head are in the PR.
