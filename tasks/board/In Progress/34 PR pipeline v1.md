# Task 34: PR pipeline v1

**Priority:** MEDIUM

[tag:phase-1] [tag:ci] [tag:M]

**Description:** Extend `pr.yml` to the full fast suite from the plan: unit, integration, contracts (Pact consumer → provider + `openapi-diff`), API smoke and UI `@smoke`, with a job summary per layer.

**Acceptance criteria:**
- [ ] Jobs ordered so cheap layers fail first; Compose stack shared by API and UI smoke.
- [ ] Contract job runs `./gradlew contractTest :app:openApiCheck` and then fails if `git diff --exit-code frontend/pacts` shows the committed pact is out of date (D11). The build job excludes both (`./gradlew build -x :app:contractTest -x :app:openApiCheck`), so the contract layer runs once and is reported as its own layer.
- [ ] `pr-gate` stays the single required check and `needs` every job, including the new ones.
- [ ] Playwright browsers cached; HTML report and traces uploaded on failure.
- [ ] Job summary table: tests run/passed/failed/flaky/skipped per layer. The pipeline fails when any layer reports a skipped test (F1 in `CONSTRAINTS.md`).
- [ ] The frontend unit tests run with `-- --coverage`, so the 80% line threshold is enforced on every PR (`CONSTRAINTS.md`, found missing at C5).
- [ ] A vulnerability scan of the Gradle and npm dependencies fails the PR on a known vulnerability rated high or critical (`CONSTRAINTS.md`, found missing at C5). The choice of scanner is recorded with its reason, and it needs no new secret or repository setting without the owner's approval.
- [ ] `npm --prefix e2e run lint` and `run typecheck` run on every PR: this lint is what rejects fixed waits, and skipped or focused UI tests.
- [ ] The header of `frontend/src/state/query.test.ts` no longer says that the form's wiring is tested only by Playwright (`filters.dom.test.ts` tests it since Task 47).

**Verification:**
- [ ] A PR runs green end to end; a deliberately broken contract makes it red, and so does a frontend change whose pact was not regenerated (then revert both). The same is shown once for a skipped test, frontend coverage below the threshold and a vulnerable dependency, on the PR or with a local run of the same command.

**Dependencies:** 10, 23, 29, 30, 31, C5

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/pr.yml`
- `.github/scripts/test-summary.*`
- `frontend/src/state/query.test.ts` (header comment)
- `CLAUDE.md` (CI)

**Estimated scope:** Medium
