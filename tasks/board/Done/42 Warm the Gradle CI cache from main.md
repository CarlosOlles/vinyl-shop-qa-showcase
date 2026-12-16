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

## Handoff (round 1, backlog-worker)

**Implementation summary:** `.github/workflows/pr.yml` gets a `push: branches: [main]` trigger, so every merge reruns the whole pipeline on `main`. `gradle/actions/setup-gradle@v6` saves the Gradle User Home (wrapper distribution, dependencies, build cache) on those runs, and PR runs restore it. `actions/setup-node` saves its npm caches from `main` the same way. The setup-gradle inputs stay at their defaults (`cache-read-only` off `main`, `cache-cleanup: on-success`, Enhanced cache provider, which is free for public repositories).

**Decision: trigger on `pr.yml`, not a dedicated `main.yml`.** I checked the official docs (github.com/gradle/actions/blob/main/docs/setup-gradle.md, v6):
- State is saved only from jobs on the default branch. Writes are disabled by default for `pull_request`, and a PR's cache is scoped to `refs/pull/N/merge`.
- Cache key: `…-gradle|<os>|<job-id>[<hash of matrix + workflow name>]-<sha>`. A restore prefers an entry from the same job and falls back to "the most recent entry saved for the same OS".

Saving from the same `build-and-smoke` job of the same workflow gives PRs the closest restore match. A dedicated workflow running only `./gradlew build` would cost fewer minutes, but PRs would then depend on the same-OS fallback.

Trade-off: each merge costs about one extra PR run. The last cold `build-and-smoke` took 1m59s; the whole pipeline takes about 3 minutes, and Task 34 will make it longer. In exchange, PR builds start warm and `main` gets a post-merge build check. The reasoning is in the comment on the trigger.

**Concurrency:**
- The group is now `pr-${{ github.event.pull_request.number || github.ref }}`, so push runs group as `pr-refs/heads/main`.
- `cancel-in-progress` is `${{ github.event_name == 'pull_request' }}`, so a run on `main` is never cancelled mid-run.
- GitHub keeps at most one pending run per group, so a burst of merges queues only the newest run.

**pr-gate:** its name and job are unchanged, and it is still the only required check (ruleset 29684569). It also runs on push to `main`, where it only reports; on pull requests it behaves exactly as before.

**Nightly (Task 35):** noted in the trigger comment as a possible later cache writer. Its entries would come from other jobs (restored only through the same-OS fallback), and they would lag up to a day behind merges.

**Files changed:** `.github/workflows/pr.yml`, `CLAUDE.md` (the CI line now mentions the push-to-main run and the caches it saves), this card.

**Tests and checks:**
- `docker run rhysd/actionlint:1.7.12` (the same image CI uses) on the worktree: exit 0, no findings.
- `actionlint` and `pr-gate` on the task PR: see the PR checks.
- No Gradle/npm code changed, so no local build was run.

**Baseline before merge** (from `gh api repos/CarlosOlles/vinyl-shop-qa-showcase/actions/caches`): only `node-cache-Linux-x64-npm-*` entries, all on `refs/pull/*/merge`, and no Gradle entry. The last cold `build-and-smoke` was 1m59s (run 49828204914, PR for task 15).

**Verification after merge** (cannot be done before; for the reviewer or orchestrator):
1. `gh run list --workflow pr.yml --branch main --event push -L 1`: the push run on the squash commit must be green (`gh run watch <id>`).
2. `gh api repos/CarlosOlles/vinyl-shop-qa-showcase/actions/caches --jq '.actions_caches[] | select(.ref=="refs/heads/main") | [.key, .size_in_bytes] | @tsv'`: must list a Gradle entry (key containing `gradle`, e.g. `gradle-home-…|Linux|build-and-smoke[…]-<sha>`) and a `node-cache-…` entry for `refs/heads/main`. Record them in this card.
3. On the next PR run, the setup-gradle job summary ("Caching for Gradle actions" section) or the `setup-gradle` step log must show the Gradle User Home restored from that key. Compare its `build-and-smoke` duration with the 1m59s baseline (`gh run view <id> --json jobs`).

**Skills used:** source-driven-development (official setup-gradle docs checked), ci-cd-and-automation conventions (pipeline left as is).

**Documentation:** CLAUDE.md CI description updated. No ADR: this is a CI tuning detail, recorded in the workflow comments.

**Remaining issues:** the post-merge checks above.

## Review (round 1, reviewer): APPROVED

**Scope checked:** PR #29 diff against `main` (1a60e9b): `.github/workflows/pr.yml`, the CI line in `CLAUDE.md` and this card. Nothing outside the owned paths changed.

**Checked against the official setup-gradle docs** (github.com/gradle/actions/blob/main/docs/setup-gradle.md, read during this review):
- The docs say that by default the action "only saves Gradle build state from Jobs on the default (`main`/`master`) branch". Other branches only restore. A `push` run on `main` therefore writes the cache with the default inputs. No `cache-read-only` or `cache-write-only` override is needed, and none was added.
- Cache key `…-gradle|<os>|<job-id>[<hash of matrix + workflow name>]-<sha>`. A restore tries the same job/workflow/matrix first, then the same OS and job, then the same OS. It looks on the current branch first, then on the default branch. The push run uses the same workflow (`PR`) and the same job (`build-and-smoke`), so PR runs get the closest restore match. This backs the worker's choice of adding the trigger to `pr.yml`.
- `cache-cleanup: on-success` is the default. The Enhanced provider is the default and is free for public repositories. The docs list no token permission for saving the cache, so `contents: read` is enough, as the new comment says.

**Correctness:**
- Concurrency: `pr-${{ github.event.pull_request.number || github.ref }}` gives PR runs the same groups as before (`pr-<n>`) and puts push runs in `pr-refs/heads/main`. `cancel-in-progress` is now `true` only for `pull_request`, so PR behaviour is unchanged and a running `main` run is never cancelled. In a burst of merges, GitHub cancels the older pending run in the group. This is harmless because no required check runs on `main` commits.
- `pr-gate` keeps its name, its `needs` and its `if: always()` logic. For pull requests its meaning is unchanged, and the ruleset (29684569) still sees the same check name.
- Push runs on `main` use no secrets. `.env` comes from the committed template, `docker compose down -v` is `if: always()` and the runner is ephemeral, so no Compose resources are left behind. Test-report artifacts are uploaded only on failure, with 14-day retention. A failing `main` run cannot block merges: the ruleset only gates PRs.
- The trade-off (about one extra pipeline run per merge, against warm PR builds plus a post-merge check of `main`) and the note on the nightly pipeline (Task 35) are in the trigger comment and in the handoff. All acceptance criteria are met.

**Tests and checks run by the reviewer:**
- `docker run rhysd/actionlint:1.7.12` on the worktree: exit 0, no findings.
- PR #29 checks on e7d882d (run 49829495016): actionlint, frontend-lint, build-and-smoke and pr-gate are all SUCCESS. The PR is mergeable, CLEAN and up to date with `main`.

**Documentation:** the `CLAUDE.md` CI line accurately describes the push-to-main run and the caches it saves. No ADR is needed: this is a CI tuning detail, documented inline.

**Findings:**
- FYI: the second verification box (a later PR run restoring the cache, with `build-and-smoke` timed before and after) can only be done on the next PR after merge. The reviewer will record the post-merge `main` run and the cache entries in the PR comment. The PR-restore evidence needs a follow-up card edit, done with the next task's PR.
