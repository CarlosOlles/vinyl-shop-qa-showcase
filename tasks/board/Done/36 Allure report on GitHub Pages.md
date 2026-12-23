# Task 36: Allure report on GitHub Pages

**Priority:** LOW

[tag:phase-1] [tag:reporting] [tag:human] [tag:M]

**Description:** One Allure report combining JUnit results (app + api-tests) and `allure-playwright`, with history and trends, published to GitHub Pages by the nightly.

**Acceptance criteria:**
- [x] The owner enables GitHub Pages with "GitHub Actions" as the source (a repository setting, outward-facing: confirmed before it is changed).
- [x] Allure results produced by every layer; categories configured to separate product failures from test failures.
- [x] History carried between runs; report published to Pages.
- [x] Playwright's native HTML report still uploaded as an artifact.

**Verification:**
- [x] After a nightly run the Pages URL shows the report with history.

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

**Done on 2026-12-23**, see "Publication" below. The commands were these; they make the report public at <https://carlosolles.github.io/vinyl-shop-qa-showcase/>:

```sh
gh api -X POST repos/CarlosOlles/vinyl-shop-qa-showcase/pages -f build_type=workflow
gh workflow run nightly.yml
```

Then `publish-report` must be green and the address must show the report. For a history of more than one run, wait for a second nightly on `main`. To turn it off again: `gh api -X DELETE repos/CarlosOlles/vinyl-shop-qa-showcase/pages`.

## Publication (2026-12-23)

The owner answered "Turn on Pages", and the orchestrator enabled it with the first command above. Source: GitHub Actions, HTTPS enforced; the `github-pages` environment accepts deployments only from `main`.

- Nightly [51280151407](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51280151407) on `main` at `8e8206c`: every job green, `publish-report` included.
- The entry page, the pyramid page and the Allure report open at <https://carlosolles.github.io/vinyl-shop-qa-showcase/>: 626 tests, all passed.
- The published `history.jsonl` has three runs on `main`: [51252357838](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51252357838) (manual), [51273134268](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51273134268) (the first one started by the schedule) and 51280151407.

**Still not verified:** the history taken from the published site, used only when there is no artifact, and the Slack link to the report, which waits for the webhook (Task 37).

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

## Review (round 1): APPROVED

Reviewed `0d26847`. No blocking findings.

**Open, so the card stays in In Review:** the owner has to enable GitHub Pages (command above); then a nightly on `main` must publish the report with its history.

**Checks**

- **Acceptance criteria:** the two that do not need Pages are met. All six layers are in the report, with three categories; Playwright's HTML report is still in `reports-e2e`. The history artifact of nightly [51249746663](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51249746663) has three runs (603, 603 and 626 tests).
- **Public content:** the whole `test-report` artifact of that nightly was searched for runner and home paths, host and user names, tokens, keys, credentials, environment variables, IP addresses and Google Analytics. Nothing found. It has no attachments, links or environment data. All its tests passed, so failures were checked separately:
- **Failed tests:** in a clone, with the results of that nightly, three Vitest tests that failed on purpose and one Java result edited to fail with local paths, a text attachment and an `environment.properties`. The report was built with the failures in the right categories; the text attachment, the file, the paths and the machine name were not in it.
- **History:** the filter of the workflow, run on made-up data, ignores expired artifacts, forks and its own run; `main` uses only its own history, and a branch its own or else that of `main`. Without a history the report still builds and starts one.
- **Pages check:** with a fake `gh`, only `main` with the source "GitHub Actions" publishes; off, another source or another branch give a notice; an API error fails the job. Pages is still off, and no environment was created.
- **Permissions:** `test-report` can only read. The rights to publish are only in `publish-report`, which checks out nothing and installs nothing.
- **Dependencies:** `allure`, `allure-vitest`, `allure-playwright` and the Java adapter. `npm audit` of `allure/`: 0; its registry signatures are valid; no new install scripts; permissive licences. The dependency scan of the PR is green.
- **PR time:** 210 s on this head and 261 s on an earlier one, against 223 to 256 s for seven recent runs without Allure: no noticeable growth. Only the `contract` job looks slower: 114 and 120 s, against 78 to 99 s in three other runs.
- **Skill record:** complete, with evidence.

**Tests run by the reviewer:** `node --test .github/scripts/*.test.mjs allure/*.test.mjs`: 94 of 94. `./gradlew build contractTest` in a clean clone: successful, and it left no changed files. Lint of `frontend/` and `e2e/`, and type check of `e2e/`: clean. Ten mutations of `build-report.mjs`: all caught by its tests.

**Not verified:** a real deployment, the history taken from the published site, and the Slack link to the published report. All need Pages.

**Notes, no action needed**

- FYI: the first nightly on `main` will show the warning "No test history". The three runs so far belong to this branch.
- FYI: when a UI test fails, its screenshot and video become public. They show only the demo shop with test data.

**Skills used:** code-review-and-quality, security-and-hardening, ci-cd-and-automation, test-driven-development.

## Closing review: APPROVED

Reviewed `021393e` ([PR 80](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/80)), documentation only. No blocking findings.

**Checks**

- **Pages settings:** read with `gh api`: source GitHub Actions, HTTPS enforced, and `main` is the only branch in the policy of the `github-pages` environment.
- **Nightlies:** 51280151407 ran on `main` at `8e8206c` with every job green, `publish-report` included. 51273134268 is the only run started by the schedule so far. It was green, with `publish-report` skipped because Pages was still off.
- **Live site:** all 1319 files of the `test-report` artifact of 51280151407 were downloaded from the site, and they are identical. The entry page has the right commit and run.
- **Reports in a browser:** the Allure report shows 626 of 626 passed. The pyramid page shows 433 tests and 626 cases.
- **History:** `history.jsonl` has three runs of 626 passed tests, at the times of the three nightlies on the card. A test opened in the live report lists its two earlier runs.
- **Public content:** all the published files were searched for runner and home paths, user and host names, tokens, keys, passwords, database addresses, private IP addresses and Google Analytics. Nothing found. The only email addresses are those of library authors in licence notices. There are no attachments.
- **README:** the link works without a login, and the text about Pages being off is gone. The other documents describe that case as a condition, so they are still right.

**Tests run by the reviewer:** `node --test .github/scripts/*.test.mjs allure/*.test.mjs`: 94 of 94. The application suites were not run locally, because no code changed; the pipeline of the PR ran them.

**Not verified:** the two points listed under "Publication".

**Notes, no action needed**

- FYI: `tasks/plan.md` is unchanged. No finished task is ticked there: the lane of the card is the record.
- FYI: the Allure page asks for `widgets/metrics.json`, which the report does not contain (404 in the browser console). The page works without it.

**Skills used:** code-review-and-quality, documentation-and-adrs.
