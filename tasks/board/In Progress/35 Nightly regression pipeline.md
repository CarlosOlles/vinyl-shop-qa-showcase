# Task 35: Nightly regression pipeline

**Priority:** MEDIUM

[tag:phase-1] [tag:ci] [tag:M]

**Description:** `nightly.yml`: full regression at every layer plus PIT, on a schedule (02:00 Madrid) and on demand, with artifacts kept for triage.

**Acceptance criteria:**
- [ ] `schedule` (UTC cron equivalent of 02:00 Europe/Madrid, comment explains DST) + `workflow_dispatch`.
- [ ] Runs all Gradle tests, contracts, `apiRegressionTest`, Playwright `@smoke` + `@regression`, PIT (`:app:pitest`) and the backend coverage gate (`:app:jacocoTestCoverageVerification`, which `CONSTRAINTS.md` runs at night; found missing at C5).
- [ ] Comment explains that GitHub disables scheduled workflows after 60 days without activity in a public repo, and how to re-enable it.
- [ ] Reports and traces uploaded as artifacts with a retention period stated in a comment.
- [ ] Job summary with the per-layer table (run/passed/failed/flaky/skipped), produced by the same `.github/scripts/test-summary.*` as the PR pipeline (Task 34); Slack (Task 37) reuses its data.

**Verification:**
- [ ] Manual `workflow_dispatch` run is green and uploads all reports.

**Dependencies:** 32, 33, 34

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/nightly.yml`
- `.github/scripts/test-summary.*`

**Estimated scope:** Medium
