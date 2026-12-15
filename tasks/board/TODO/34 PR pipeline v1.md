# Task 34: PR pipeline v1

**Priority:** MEDIUM

[tag:phase-1] [tag:ci] [tag:M]

**Description:** Extend `pr.yml` to the full fast suite from the plan: unit, integration, contracts (Pact consumer → provider + `openapi-diff`), API smoke and UI `@smoke`, with a job summary per layer.

**Acceptance criteria:**
- [ ] Jobs ordered so cheap layers fail first; Compose stack shared by API and UI smoke.
- [ ] Contract job runs `./gradlew contractTest :app:openApiCheck` and then fails if `git diff --exit-code frontend/pacts` shows the committed pact is out of date (D11). The build job excludes both (`./gradlew build -x :app:contractTest -x :app:openApiCheck`), so the contract layer runs once and is reported as its own layer.
- [ ] `pr-gate` stays the single required check and `needs` every job, including the new ones.
- [ ] Playwright browsers cached; HTML report and traces uploaded on failure.
- [ ] Job summary table: tests run/passed/failed/flaky/skipped per layer.

**Verification:**
- [ ] A PR runs green end to end; a deliberately broken contract makes it red, and so does a frontend change whose pact was not regenerated (then revert both).

**Dependencies:** 10, 23, 29, 30, 31, C5

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/pr.yml`
- `.github/scripts/test-summary.*`

**Estimated scope:** Medium
