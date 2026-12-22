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
