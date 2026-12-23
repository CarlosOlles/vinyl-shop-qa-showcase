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
- [x] After the merge, the run on `main` is green and the dependency graph (`gh api repos/{owner}/{repo}/dependency-graph/sbom`) lists Maven packages, with the versions the build resolves.
  - Done at `c9e8c69` on 2026-12-23: run green, 391 Maven packages listed, with the fixed versions of Task 34 (https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51202065282). Dependabot then opened three alerts below high: Task 50.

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


---

## Review (round 1): APPROVED

Reviewed ref: `502fb20`. No blocking findings.

**Write permission and trigger**
- `permissions: {}` at the top, `contents: write` on `submit-gradle` only. The only trigger is `push` to `main`, so no pull request event starts it. The repository's default token permission is `read`.
- The three pinned commits are the ones the tags `actions/checkout` v7.0.1, `actions/setup-java` v6.3.0 and `gradle/actions` v6.5.0 point to (checked with the GitHub API).

**What is submitted** (reproduced locally, nothing sent to GitHub: the init scripts of the pinned `gradle/actions` commit, plugin 1.5.1, the action's task, and the workflow's three filter values)
- 391 entries against 396 in `resolvedDependencies`. Only in the graph: `org.gradle:gradle-core:9.9.4`. Only in the list: the 6 Gradle plugin markers. Same as the handoff.
- 106 `runtime` entries, exactly `productionRuntimeClasspath`. Bouncy Castle appears only as 1.87.
- The plugin matches its filters against the whole name, so `:app` does not match `:api-tests`. The action does not overwrite the two scope variables.
- I did not reproduce the numbers without the filter (584 entries, 194 extra).

**Acceptance criteria:** all four met. The post-merge verification stays unticked; the orchestrator does it.

**Documentation:** the test strategy table and the `CLAUDE.md` line match the workflow. Only owned paths changed; no secrets in the diff.

**Checks run:** `actionlint` 1.7.12 on all workflows, no findings; both Gradle dependency tasks, successful. No tests run locally, as no code they cover changed; the pipeline runs them on the pull request.

**Worker's skill record:** present, with evidence for each skill. Skipping `test-driven-development` is justified: there is no code with behaviour.

**Optional, not required**
- **Optional:** the action receives the write token as an input, and Gradle runs as its child process, so a malicious Gradle plugin merged to `main` could read it. The action's `generate-and-upload` and `download-and-submit` modes would split this into a read-only job and a small write job. One job is the setup the action documents, so this is a possible later hardening.
- **Optional:** `validate-wrappers` is off by default in this action, unlike in `setup-gradle`. `pr.yml` already validates the wrapper before a merge; `validate-wrappers: true` would repeat it next to the write token.

**Skills used:** `ci-cd-and-automation`, `security-and-hardening`, `source-driven-development`, `code-review-and-quality`.
