# Task 49: Send the Gradle dependencies to GitHub

**Priority:** MEDIUM

[tag:phase-1] [tag:ci] [tag:security] [tag:S]

**Description:** `CONSTRAINTS.md` leaves vulnerabilities below high to Dependabot alerts, which the owner turned on on 2026-12-22. GitHub cannot read the Gradle dependencies: on 2026-12-23 its dependency graph listed 439 npm packages and no Maven package, so the alerts say nothing about the backend. They stayed at 0 while the scan of Task 34 found two critical and two high vulnerabilities there. Submit the resolved Gradle dependencies to GitHub's dependency graph after each push to `main`.

**Acceptance criteria:**
- [x] A workflow submits the resolved dependencies of every module on each push to `main`, with the official Gradle action. It never runs on pull requests, so `pr-gate` does not depend on it.
- [x] `contents: write`, which the submission API needs, is given to that job only, with a comment saying why. No new secret or repository setting.
- [x] The build and test dependencies that are not part of the shop are included or left out on purpose, with the reason in a comment.
- [x] `docs/test-strategy.md` says what the scan of the pull request covers, what the alerts cover, and where to see each.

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

---

## Handoff (round 1)

**Summary.** New workflow `dependency-graph.yml`: on each push to `main`, `gradle/actions/dependency-submission` resolves the dependencies of every module and submits them. The post-merge verification stays open: nothing was submitted from the branch.

**Files.** `.github/workflows/dependency-graph.yml` (new), `docs/test-strategy.md` ("Dependency vulnerabilities"), `CLAUDE.md` (CI), this card.

**Decisions**
- **Included:** test libraries, tools and Gradle plugins, the same scope as `dependency-scan`. What the application ships is labelled `runtime`, the rest `development`, through two variables of the action's Gradle plugin, so the alerts can be filtered.
- **Left out:** `detachedConfiguration.*`. With the action's defaults the graph had 584 entries, 194 of them not in the resolved list: 190 BOMs and parent POMs, `gradle-core`, and three Bouncy Castle 1.81 modules that the build replaces with 1.87. Those would have raised false alerts. Limit: a future plugin that resolves a real tool in an unnamed configuration would not be reported (`dependency-scan` has the same limit).
- **Actions pinned to a commit**, unlike `pr.yml`: this is the only job with a write token. Dependabot's `github-actions` updates cover them.
- **`cache-read-only: true`:** the Gradle cache stays the responsibility of `pr.yml` (Task 42).
- **Concurrency:** one run at a time. In a burst of merges GitHub drops the pending runs in the middle; the newest commit is always submitted.

**Checks run**
- `actionlint` 1.7.12 (Docker) on all workflows: no findings.
- Graph generated locally, without submitting: the init scripts of `gradle/actions` v6 (plugin 1.5.1), the action's task and arguments, and the values read from the workflow file. Compared with `resolvedDependencies` (396 versions): 390 are the same. Only in the graph: `org.gradle:gradle-core:9.9.4`, the Gradle in use, which the plugin always adds. Only in the list: 6 Gradle plugin markers (`*.gradle.plugin`), empty POMs that point to the real plugin, which is in the graph.
- The 106 `runtime` entries are exactly the 106 of `:app`'s `productionRuntimeClasspath`.
- No Gradle or frontend tests run: no application, test or build file changed.

**Not checked before the merge.** The submission itself and the workflow running on GitHub. To check afterwards: the run on `main`, then `gh api repos/{owner}/{repo}/dependency-graph/sbom`. New Dependabot alerts are expected for the lower-rated findings that Task 34 left open.

**Skills used**
- `ci-cd-and-automation`: separate workflow outside `pr-gate`, timeout, concurrency, cache.
- `source-driven-development`: action docs, `action.yml` and sources at v6, plugin README, GitHub docs on scopes; links in the workflow.
- `security-and-hardening`: permission on the job only, pinned actions, `persist-credentials: false`.
- `documentation-and-adrs`: comparison table in the test strategy. No ADR: easy to reverse.
- Skipped `test-driven-development`: no code with behaviour; the comparison above is the check.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/68
