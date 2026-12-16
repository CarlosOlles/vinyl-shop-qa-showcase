# Task 42: Warm the Gradle CI cache from main

**Priority:** MEDIUM

[tag:phase-1] [tag:ci] [tag:S]

**Description:** Follow-up 3 from checkpoint C2. `gradle/actions/setup-gradle` writes the Gradle User Home cache only from runs on the default branch. Other branches and PRs get it read-only by default (`cache-read-only`). No workflow runs on `main` yet (`pr.yml` only triggers on `pull_request`), so the cache is never written and every PR build starts cold. `gh api repos/CarlosOlles/vinyl-shop-qa-showcase/actions/caches` lists only `node-cache-*` entries for `refs/pull/*/merge`. Make a run on `main` write the Gradle cache so PR builds restore it. Check the current setup-gradle docs (caching, `cache-read-only`, `cache-write-only`, cache cleanup) before writing it.

**Acceptance criteria:**
- [ ] A workflow run on `push` to `main` (a `push: branches: [main]` trigger on `pr.yml`, or a small dedicated workflow) runs the same Gradle build as the PR, with `setup-gradle` allowed to write the cache. The choice and its trade-off (runner minutes vs. PR speed) are in a comment and in the handoff. If `pr.yml` gets the trigger, its `concurrency` group still works without a PR number.
- [ ] `pr-gate` stays the only required check, and its meaning for pull requests does not change.
- [ ] Workflow config is commented (why it runs on `main`, what it caches), as `CLAUDE.md` requires.
- [ ] The nightly pipeline (Task 35) is noted as a later alternative cache writer, if it would be one.

**Verification:**
- [ ] After merge: the run on `main` succeeds and `gh api repos/CarlosOlles/vinyl-shop-qa-showcase/actions/caches` lists a Gradle cache entry for `refs/heads/main`. Record it in the card. If it cannot be checked before merge, the reviewer records it after the merge.
- [ ] A later PR run logs a Gradle cache restore (setup-gradle job summary or log), with the `build-and-smoke` time before and after.
- [ ] `actionlint` and `pr-gate` are green on the task PR.

**Dependencies:** 10

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/pr.yml` (or a new `.github/workflows/main.yml`)
- `CLAUDE.md` (only if a command or workflow description changes)

**Estimated scope:** S
