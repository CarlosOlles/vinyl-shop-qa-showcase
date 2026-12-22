## Review report (round 2): APPROVED

Reviewed: `e63eda8`, which includes `main` up to Task 48 (#67). No open findings.

**Round 1 findings**

- **1 (blocking): fixed.** I repeated the case with `@Tag("contracts")`. Gradle still succeeds with 0 provider tests, but the summary now exits with 1 and says `Contract: no test results in app/build/test-results/contractTest`. With the tag restored, the layer shows 29 tests again.
- **2 (optional): done.** All four script changes that survived in round 1 now fail a test. So do two new ones that switch off the check of round 1's finding.
- **3 and 4 (nits): done.**

**Changes since round 1.** Only the two scripts' tests, `test-summary.mjs`, comments, docs and the card. No test or threshold was weakened, and the docs match the new behaviour.

**CI on the reviewed commit** ([run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51198023652)): every job green, 0 high or critical vulnerabilities, nothing failed, flaky or skipped.

| Layer | Tests | Against round 1 |
|---|---:|---|
| Unit (frontend) | 177 | 5 more, the 5 tests added by #67 |
| Unit (backend) | 116 | same |
| Integration | 227 | same |
| Contract | 29 | same |
| API E2E | 20 | same |
| UI E2E | 1 | same: only `@smoke` runs here |

**Run by the reviewer this round:** the script tests (29 of 29) and `./gradlew contractTest :app:openApiCheck` (green). The other layers were run locally in round 1 and by CI on this commit.

**For Task 35.** As the handoff says, a nightly that runs only `apiRegressionTest` needs its own report list for API E2E.

**Skills.** Reviewer: `test-driven-development`, `ci-cd-and-automation`, `code-review-and-quality`. The worker's record is present, with evidence.

---

## Review report (round 1): CHANGES_REQUESTED

Reviewed: `cd45911` merged with `main` at `2931611`. One blocking finding; everything else holds.

### Blocking

**1. The pipeline stays green when the contract is never verified against the API** (`.github/scripts/test-summary.mjs`, `readReports` and `findProblems`)

A layer is checked only as a whole, but most layers add up several reports. A missing report is read as "no tests", and the other reports of the layer hide it.

Reproduced on this branch, then restored:

1. Change `@Tag("contract")` to `@Tag("contracts")` in `FrontendContractVerificationTest`.
2. `./gradlew :app:contractTest` runs 0 tests, writes no report and ends with BUILD SUCCESSFUL.
3. `test-summary.mjs` shows `Contract | 15 | 15 | 0 | 0 | 0` instead of 29 and reports no problem for the layer.

The provider verification is the half of the contract that catches a backend change breaking the frontend. The script's header names this exact risk: "a layer that silently ran nothing looks as green as one that passed". Skipped tests in a report that moved or was not written are missed in the same way.

**What to change**

- Fail when any path listed in a layer's `reports` has no tests, and name the path in the message.
- Add tests: one report of a layer missing, and one present but without tests, while the others have results.
- Show the case above once (a local run is enough).
- Correct the header, the `pr.yml` comment and `docs/test-strategy.md` ("Results per layer"), which speak only of a layer without results.

### Optional

**2. Missing test cases.** Four changes to the scripts leave all 23 tests green. The code is correct today, so this does not block:

- `>= HIGH_SCORE` to `>`: no case for a score of exactly 7.0 without a word rating.
- Removing `CRITICAL`: no case for that word without a score.
- Removing `process.exitCode = 1` in either script. The red runs prove both exit codes now, but no test protects them later.

**3. Nit.** `test-summary.mjs` run locally also counts old reports: it showed 6 contract failures left on disk by an earlier experiment. One sentence in `CLAUDE.md` would avoid confusion.

**4. Nit.** The comment above `build-and-smoke` in `pr.yml` has one line far longer than the others.

### Checked and correct

- **Version bumps.** Checked against osv.dev: the old versions have the advisories the handoff describes, and the new ones (Tomcat 11.0.30, Bouncy Castle 1.87, Guava 33.7.2-jre, Jackson 2.21.10) have none. The resolved versions are the intended ones. Nothing is suppressed: no scanner configuration or ignore list exists.
- **Scan.** Repeated locally: 0 high or critical, 3 lower. The pinned digest is the one of `v2.7.1`.
- **TEMPORARY commits.** All three are fully reverted: the diff between `4b55719` and `62fd390` is empty.
- **Thresholds and tests.** None weakened, removed or skipped.
- **`pr-gate`.** Needs all seven other jobs, and fails on failed, cancelled and skipped ones.
- **Permissions.** Read-only token, no secrets. Actions use major version tags, as before this PR.
- **Red cases.** The three red runs failed in the steps the handoff names, with `pr-gate` red each time.

### Tests run by the reviewer

| Command | Result |
|---|---|
| `node --test .github/scripts/*.test.mjs` | 23 of 23 |
| `./gradlew build` with the CI exclusions, and `:app:test --rerun` | green; 116 unit and 227 integration |
| `./gradlew contractTest :app:openApiCheck` | green; 29 tests, no pact drift |
| Frontend unit tests with coverage | 172 of 172, 97.3% of lines |
| Lint of `frontend` and `e2e`, type check of `e2e` | clean |
| API smoke plus `OpenApiValidationTest`, on a Compose stack | 20 of 20 |
| Playwright `@smoke` | 1 of 1 |

Not run: `:app:pitest`, and the coverage failure below 80%, which the handoff reports from a local run. After these tests, `main` moved again (Task 48, #67) and was merged into the branch; that merge was not tested locally, so rely on its CI run.

### Skills

- Reviewer: `ci-cd-and-automation`, `security-and-hardening`, `test-driven-development`, `code-review-and-quality`.
- Worker's record: present, with evidence, and it covers the type of change.

---

# Task 34: PR pipeline v1

**Priority:** MEDIUM

[tag:phase-1] [tag:ci] [tag:M]

**Description:** Extend `pr.yml` to the full fast suite from the plan: unit, integration, contracts (Pact consumer → provider + `openapi-diff`), API smoke and UI `@smoke`, with a job summary per layer.

**Acceptance criteria:**
- [x] Jobs ordered so cheap layers fail first; Compose stack shared by API and UI smoke.
- [x] Contract job runs `./gradlew contractTest :app:openApiCheck` and then fails if `git diff --exit-code frontend/pacts` shows the committed pact is out of date (D11). The build job excludes both (`./gradlew build -x :app:contractTest -x :app:openApiCheck`), so the contract layer runs once and is reported as its own layer.
- [x] `pr-gate` stays the single required check and `needs` every job, including the new ones.
- [x] Playwright browsers cached; HTML report and traces uploaded on failure.
- [x] Job summary table: tests run/passed/failed/flaky/skipped per layer. The pipeline fails when any layer reports a skipped test (F1 in `CONSTRAINTS.md`).
- [x] The frontend unit tests run with `-- --coverage`, so the 80% line threshold is enforced on every PR (`CONSTRAINTS.md`, found missing at C5).
- [x] A vulnerability scan of the Gradle and npm dependencies fails the PR on a known vulnerability rated high or critical (`CONSTRAINTS.md`, found missing at C5). The choice of scanner is recorded with its reason, and it needs no new secret or repository setting without the owner's approval.
- [x] `npm --prefix e2e run lint` and `run typecheck` run on every PR: this lint is what rejects fixed waits, and skipped or focused UI tests.
- [x] The header of `frontend/src/state/query.test.ts` no longer says that the form's wiring is tested only by Playwright (`filters.dom.test.ts` tests it since Task 47).

**Verification:**
- [x] A PR runs green end to end; a deliberately broken contract makes it red, and so does a frontend change whose pact was not regenerated (then revert both). The same is shown once for a skipped test, frontend coverage below the threshold and a vulnerable dependency, on the PR or with a local run of the same command.

**Dependencies:** 10, 23, 29, 30, 31, C5

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/pr.yml`
- `.github/scripts/test-summary.*`
- `frontend/src/state/query.test.ts` (header comment)
- `CLAUDE.md` (CI)

**Estimated scope:** Medium

## Handoff (ready for review)

**Done.** `pr.yml` runs every fast layer, and two scripts in `.github/scripts/` decide on the results: `test-summary.mjs` (table per layer, fails on a skipped test or an empty layer) and `vulnerability-gate.mjs` (severity limit for the scan). The job graph is at the top of `pr.yml`. `OpenApiValidationTest` now also runs on pull requests.

**The scan found real vulnerabilities**, so this PR also changes dependency versions. All are small bumps:

| Library | Used by | Before | Now |
|---|---|---|---|
| Tomcat (critical) | the application | 11.0.27 | 11.0.30, through Spring Boot 4.2.0 → 4.2.1 |
| Bouncy Castle (critical) | tests (pact-jvm) | 1.81 | 1.87 |
| Guava (high) | tests (openapi-diff, OpenAPI validator) | 32.1.3-android | 33.7.2-jre |
| Jackson 2 (high) | tests (OpenAPI validator) and the node-gradle plugin | 2.21.3 and 2.14.2 | 2.21.10 |

The last three are constraints ("Security floors" in `gradle/libs.versions.toml`), because the tools bring the old versions themselves, and Dependabot proposes no update of those tools. Dependabot's #43 is the same Spring Boot bump; it was not touched.

**Evidence**

| Case | Result | Where |
|---|---|---|
| Everything green | 565 tests in 6 layers, 0 failed, 0 skipped; 4 min 12 s (limit 15) | [run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51191790939) |
| Broken contract | `contract` red, 6 interactions failed | [run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51192879132) |
| Skipped test | `build-and-smoke` green, `test-summary` red and names the test | same run |
| Vulnerable dependency (Tomcat 11.0.27) | `dependency-scan` red | same run |
| Pact not regenerated | contract tests green, drift step red | [run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51193705217) |
| UI smoke fails | HTML report, trace and video in the `test-reports` artifact | [run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51194440279) |
| Coverage below 80% | exit code 1 at 18% | local: the CI command limited to `src/state` |

`pr-gate` was red in all three red runs. Each red case is a TEMPORARY commit followed by its revert; together they change nothing, and the squash merge drops them.

**Tests.** `node --test .github/scripts/*.test.mjs`: 23 of 23, written first and seen failing. Every command of the pipeline also run locally with the new versions, plus `:app:pitest` (90% killed, as before).

**Decisions**

- Scanner: `osv-scanner`, pinned by digest, with no secret and no repository setting. GitHub's dependency review action only sees what a PR changes and needs a setting or a write token for Gradle. Reasons in `docs/test-strategy.md`, "Dependency vulnerabilities".
- The scan includes the test libraries and Gradle plugins, not only what is shipped.
- The build also leaves out `:app:frontendTest`, which the card does not list: those tests run in `frontend` with coverage and would run twice.
- `frontend-lint` became `frontend` and `actionlint` became `pipeline-checks`, because they do more now.
- `pr-gate` also fails when a job was skipped.
- Playwright's guide advises against caching browsers; the card asks for it, so it is cached, with that noted in the workflow.
- Unit and backend integration tests share a Gradle task. The summary separates them by the Spring test annotation, a rule Task 43 can reuse.

**Dependabot alerts.** The owner approved them on 2026-12-22. They are on, with 0 open alerts (checked 2026-12-23).

**Skills used**

- `ci-cd-and-automation`: order of the jobs, caches, reports on failure.
- `source-driven-development`: docs of osv-scanner, Gradle locking, Playwright and the artifact actions read before use.
- `test-driven-development`: both test files written and seen failing before the scripts.
- `security-and-hardening`: findings triaged by where the library is used; image pinned by digest; token stays read-only.
- `documentation-and-adrs`: strategy and `CLAUDE.md`. No ADR: the scanner is easy to replace, so its reasons are in the strategy.

**Remaining**

- A new advisory can turn any PR red without a change of its own. That follows from the rule; the strategy says what to do.
- Dependabot does not update the scanner's image, and nothing says when a security floor is no longer needed. Both need a look now and then.
- `CONSTRAINTS.md` still describes some of these checks as planned for Task 34. It is the owner's file, so it was not edited.

**PR.** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/66

## Handoff, round 2 (ready for review)

This replaces what round 1 says about `test-summary` and the number of script tests.

**1 (blocking), fixed.** Every report of a layer is now mandatory: the summary fails when one is missing or has no tests, and names its path, in the log and on the summary page. The header of the script, the comment in `pr.yml`, `docs/test-strategy.md` and `CLAUDE.md` say so.

- Written first and seen failing: a report missing, and one without tests, while the others of the layer have results; the report shared by unit and integration tests when one of the two kinds is absent; and the exit code of the real command.
- The reviewer's case, run locally with `@Tag("contracts")`: Gradle still ends with BUILD SUCCESSFUL and the table shows 15 contract tests, but the summary exits with 1 and `Contract: no test results in app/build/test-results/contractTest`. With the tag restored: 29 tests, no problem reported.

**2 (optional), done.** Tests for a score of exactly 7.0, for `CRITICAL` without a score, and for the exit code of both scripts.

**3 and 4 (nits), done.** `CLAUDE.md` says that old reports are counted locally; the long comment line is wrapped.

**Tests.** `node --test .github/scripts/*.test.mjs`: 29 of 29. `./gradlew contractTest :app:openApiCheck`: green. `actionlint`: clean. The other layers were not run again locally, because only the scripts, comments and docs changed; the pull request runs them all.

**For Task 35.** The list for API E2E names `apiSmokeTest` and `apiRegressionTest`, because the pull request runs both. A nightly that runs only `apiRegressionTest` needs its own list for that layer, or the summary will fail on the missing report.

**Skills used**

- `test-driven-development`: 7 tests seen failing before the change to `test-summary.mjs`. The added cases for the vulnerability gate passed at once, as expected: they protect code that was already correct.
- `ci-cd-and-automation`: the gate now fails when a suite stops running.
