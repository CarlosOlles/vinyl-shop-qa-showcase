# Task 49: Send the Gradle dependencies to GitHub

**Priority:** MEDIUM

[tag:phase-1] [tag:ci] [tag:security] [tag:S]

**Description:** `CONSTRAINTS.md` leaves vulnerabilities below high to Dependabot alerts, which the owner turned on on 2026-12-22. GitHub cannot read the Gradle dependencies: on 2026-12-23 its dependency graph listed 439 npm packages and no Maven package, so the alerts say nothing about the backend. They stayed at 0 while the scan of Task 34 found two critical and two high vulnerabilities there. Submit the resolved Gradle dependencies to GitHub's dependency graph after each push to `main`.

**Acceptance criteria:**
- [ ] A workflow submits the resolved dependencies of every module on each push to `main`, with the official Gradle action. It never runs on pull requests, so `pr-gate` does not depend on it.
- [ ] `contents: write`, which the submission API needs, is given to that job only, with a comment saying why. No new secret or repository setting.
- [ ] The build and test dependencies that are not part of the shop are included or left out on purpose, with the reason in a comment.
- [ ] `docs/test-strategy.md` says what the scan of the pull request covers, what the alerts cover, and where to see each.

**Verification:**
- [ ] After the merge, the run on `main` is green and the dependency graph (`gh api repos/{owner}/{repo}/dependency-graph/sbom`) lists Maven packages, with the versions the build resolves.

**Dependencies:** 34

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/dependency-graph.yml`
- `docs/test-strategy.md`
- `CLAUDE.md` (CI)

**Estimated scope:** Small
