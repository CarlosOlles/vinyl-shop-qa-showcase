# Task 35: Nightly regression pipeline

**Priority:** MEDIUM

[tag:phase-1] [tag:ci] [tag:M]

**Description:** `nightly.yml`: full regression at every layer plus PIT, on a schedule (02:00 Madrid) and on demand, with artifacts kept for triage.

**Acceptance criteria:**
- [x] `schedule` (UTC cron equivalent of 02:00 Europe/Madrid, comment explains DST) + `workflow_dispatch`.
- [x] Runs all Gradle tests, contracts, `apiRegressionTest`, Playwright `@smoke` + `@regression`, PIT (`:app:pitest`) and the backend coverage gate (`:app:jacocoTestCoverageVerification`, which `CONSTRAINTS.md` runs at night; found missing at C5).
- [x] Comment explains that GitHub disables scheduled workflows after 60 days without activity in a public repo, and how to re-enable it.
- [x] Reports and traces uploaded as artifacts with a retention period stated in a comment.
- [x] Job summary with the per-layer table (run/passed/failed/flaky/skipped), produced by the same `.github/scripts/test-summary.*` as the PR pipeline (Task 34); Slack (Task 37) reuses its data.

**Verification:**
- [x] Manual `workflow_dispatch` run is green and uploads all reports.
  - Done on `main` at `a102bf9` on 2026-12-23: all 6 jobs green, all 9 artifacts uploaded (https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51204347919).

**Dependencies:** 32, 33, 34

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/nightly.yml`
- `.github/scripts/test-summary.*`

**Estimated scope:** Medium

## Handoff (ready for review)

**Done.** `nightly.yml` runs every layer in parallel (`frontend`, `backend`, `contract`, `e2e`), `mutation` next to them, and `test-summary` at the end. `test-summary.mjs` takes `nightly` as an argument: a list of its own that asks for `apiRegressionTest` only. Without an argument it does what it did for pull requests.

**Proof on the branch.** GitHub only accepts `workflow_dispatch` once the file is on `main`, so a temporary `push` trigger ran the same jobs. It was removed afterwards.

| Run | Result |
|---|---|
| [Green](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51200627126), 2 minutes | 603 tests in 6 layers, 0 failed, 0 flaky, 0 skipped; PIT and coverage passed; all 9 artifacts uploaded, contents checked |
| [Red on purpose](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51201147760) | One API test failing, one `@Disabled`, one UI test failing, PIT threshold at 99. The UI tests still ran after the API failure; `test-summary` names all three tests; `mutation` red; trace, video and Compose logs in `reports-e2e` |

The red case and the trigger are TEMPORARY commits followed by their reverts; the squash merge drops them. A missing report was not provoked in a real run: a unit test runs the real command without the `apiRegressionTest` report and expects exit code 1.

**Still open, after the merge.** The verification box: `gh workflow run nightly.yml` on `main`, green, with all reports.

**Tests.** `node --test .github/scripts/*.test.mjs`: 36 of 36, 7 of them new. `actionlint` 1.7.12: clean. The test suites were run by the two runs above, not locally.

**Decisions**

- Cron `7 1 * * *` in UTC, as the card asks: 02:07 in winter, 03:07 in summer. Minute 7 because GitHub's docs say that runs at the start of an hour can be delayed or dropped. GitHub now also accepts `timezone: "Europe/Madrid"` on a schedule, which would keep the same local time all year; the card asks for UTC, so it was not used.
- Playwright runs with `npm test` (no tag filter), so a test whose tag was forgotten still runs.
- The backend coverage gate is a step of its own, after the tests, so a red run says which of the two it was.
- The Gradle jobs only read the cache; saving four more entries per commit could push out those of the pull requests.
- Lint, the dependency scan and the pact drift check are not repeated: `pr.yml` runs them on every push to `main`.
- Reports are kept for 30 days, also on green runs.

**For Tasks 36, 37 and 43.** The raw results are in the `test-results-*` artifacts. `readLayers(root, NIGHTLY_LAYERS)` reads them and the new `countResults(layer)` gives `{ run, passed, failed, flaky, skipped }`; the table uses the same function.

**Documentation.** `docs/test-strategy.md` (order and artifacts of the nightly), `docs/triage-guide.md` (red only on mutation or coverage), `CLAUDE.md` (CI). No ADR: ADR 0002 already holds the decision.

**Skills used**

- `ci-cd-and-automation`: independent jobs, caches, artifacts, and a red run to see the gates fail.
- `source-driven-development`: GitHub's docs on schedules, disabled workflows and `workflow_dispatch`, and those of setup-gradle and upload-artifact, read before writing.
- `test-driven-development`: 4 of the new tests seen failing before the script changed. The other 3 passed at once: two guard the nightly's exit code, one that both pipelines have the same layers.
- `incremental-implementation`: script, then workflow, then docs, each checked before the next.
- `documentation-and-adrs`: the docs above.

**Remaining.** `CONSTRAINTS.md` and the strategy still mention the unified report and Slack as planned (Tasks 36 and 37).

**PR.** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/69

## Review, round 1: APPROVED

Reviewed at `ed32342`, clean checkout, up to date with `main` (`c9e8c69`). No blocking findings.

**Checked by the reviewer**

| Question | Evidence |
|---|---|
| Script tests | `node --test .github/scripts/*.test.mjs`: 36 of 36 |
| Do the new tests catch a regression? | Six conditions of `test-summary.mjs` broken one at a time, in a copy: the suite failed each time |
| Workflow syntax | `actionlint` 1.7.12: clean |
| Pull request summary unchanged | Without an argument the script still uses `LAYERS`, which did not change; a test pins that the smoke report is still required; `test-summary` passed on this pull request |
| Green run | [51200627126](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51200627126): 603 tests in 6 layers, 0 failed, flaky or skipped. The log shows that every suite really ran; none came from a cache. PIT 90%. 9 artifacts, expiring after 30 days |
| Red run | [51201147760](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51201147760): `test-summary` names the failed API test, the skipped one and the failed UI test. The UI tests ran after the API failure. `mutation` is red. Trace, video and Compose logs are in `reports-e2e` |
| Temporary commits | `nightly.yml`, the scripts, `app`, `api-tests` and `e2e` are identical to the first commit, before the trigger and the red case. The pull request changes only the owned paths |
| Secrets in artifacts | Artifacts of both runs downloaded, nested zips and the embedded Playwright report unpacked (899 files): no token, key, authorization header or `.env` value found |

**Nothing goes missing in silence.** A failed or skipped step leaves its report out, and `test-summary` fails on a missing report. It runs after failed jobs too. `mutation` and the coverage gate fail their own job. A stopped schedule is the one silent case; GitHub offers no signal for it and the workflow comment says how to turn it on again.

Not run by the reviewer: the test suites themselves, locally. The evidence for them is the two runs above and the pull request pipeline.

**Not blocking**

- Optional: if `e2e` reaches its 45 minute limit, the upload steps with `!cancelled()` may be skipped, and the logs and traces lost just when a hang needs them. The run would still be red. A `timeout-minutes` on the UI test step, below the job's limit, would keep them. Not tested, read from the workflow only.
- Nit: one line of the header comment in `test-summary.mjs` ("reports in the same way: ...") was not wrapped again.

**Skill record of the worker:** present, with evidence, and it covers the change (`ci-cd-and-automation`, `test-driven-development`, `source-driven-development`).

**Skills used in the review:** `ci-cd-and-automation`, `test-driven-development`, `code-review-and-quality`.

**Still open, on purpose:** the verification box. GitHub accepts `gh workflow run nightly.yml` only once the file is on `main`; the orchestrator runs it after the merge.
