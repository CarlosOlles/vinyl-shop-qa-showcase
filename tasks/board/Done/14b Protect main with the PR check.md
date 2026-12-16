# Task 14b: Protect main with the PR check

**Priority:** HIGH

[tag:phase-0] [tag:human] [tag:XS]

**Description:** Turn on branch protection for `main` once `pr.yml` exists, so no change (human or agent) can land without a pull request and a green PR pipeline. Free on a public repo (D8).

**Acceptance criteria:**
- [x] `main` protected (branch protection rule or ruleset): changes only through PRs; the `pr-gate` job from `pr.yml` is the only required status check, so later restructuring of the other jobs (Task 34) does not break protection; branches must be up to date before merging.
- [x] Force-push and deletion of `main` blocked; no bypass list (the owner goes through PRs too).
- [x] README updated: protection is active from this point on.

**Verification:**
- [x] A direct push to `main` is rejected.
- [x] A PR with a failing `pr-gate` cannot be merged; a green one can.

**Dependencies:** 10, 14a

**Parent:** 14

**Children:** None

**Files likely touched:**
- `README.md`
- GitHub settings

**Estimated scope:** XS

---

## Handoff (round 1, backlog-worker)

**Status:** applied and verified in round 1 after the owner answered (see "Owner answer and verification").

**Implementation summary**
- `.github/rulesets/main.json`: repository ruleset body for `POST /repos/{owner}/{repo}/rulesets`, checked against the official docs ("Create a repository ruleset" and "Available rules for rulesets"). Targets `refs/heads/main`, `enforcement: active`, `bypass_actors: []`; rules `deletion`, `non_fast_forward`, `pull_request` (squash only, 0 required approvals), `required_status_checks` (`pr-gate` only, `integration_id: 15368` = GitHub Actions, `strict_required_status_checks_policy: true`).
- `.github/rulesets/README.md`: explains every rule and why (JSON cannot hold comments, CLAUDE.md requires commented config), plus the exact create / inspect / update commands.
- `README.md`: "How changes land" now describes the active protection (replaces the "starts at Task 14b" sentence).
- Verified before writing: the repo currently has no ruleset (`GET .../rulesets` returns `[]`) and no classic branch protection (404). The `pr-gate` check runs on merged PR #21 report `app.id 15368`, slug `github-actions`.

**Decisions**
- Ruleset rather than classic branch protection: versionable as a JSON file in the repo, re-appliable with `PUT`, and the recommended mechanism in current GitHub docs.
- `required_approving_review_count: 0`: the card does not ask for reviews, and with an empty bypass list a required approval would lock the single maintainer out (GitHub forbids approving your own PR). This replaces the old README wording "required reviews".
- `integration_id` pinned to GitHub Actions so a commit status named `pr-gate` from another source cannot satisfy the gate.
- `allowed_merge_methods: ["squash"]`: matches the 14a repo merge settings.

**Files changed:** `README.md`, `.github/rulesets/main.json`, `.github/rulesets/README.md`, this card (moved TODO -> In Progress).

**Tests and results**
- `node -e "JSON.parse(...)"` on `main.json`: valid JSON.
- No code changed, so no Gradle/npm run locally. PR #22 (https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/22) `pr.yml` run 49775467724: actionlint, frontend-lint, build-and-smoke and pr-gate all passed (4/4). Final run on head `1c6b9f2`: run 49779241383 (2nd attempt, the 1st hit a Maven Central HTTP 429), all four jobs passed (4/4).
- Verification: see "Owner answer and verification" below.

**Skills used:** none beyond the worker workflow (docs checked via the official GitHub REST and rulesets pages).

**Documentation:** README.md and `.github/rulesets/README.md` (above). `CLAUDE.md`, `tasks/plan.md` and `pr.yml` already describe `pr-gate` as the only required check; no change needed. Out of my ownership, for the orchestrator: the settings exception "Until branch protection exists (Task 14b), the reviewer squash-merges once local verification passes..." becomes obsolete once the ruleset is applied; with `strict` on, parallel PRs must be updated with `main` and re-run before merging.

**Remaining:** none for this card. For the orchestrator: retire the settings exception about merging before branch protection exists.

## Owner question

**Context.** `main` has no protection today. Task 14b needs a ruleset; applying it is an outward-facing repository-settings change, and only 14a had standing approval for that.

**Command to run (or to approve that the worker runs), from the repo root, on the merged or PR branch content:**

```sh
gh api --method POST -H "Accept: application/vnd.github+json" \
  repos/CarlosOlles/vinyl-shop-qa-showcase/rulesets --input .github/rulesets/main.json
```

Then check: `gh api repos/CarlosOlles/vinyl-shop-qa-showcase/rules/branches/main` lists `deletion`, `non_fast_forward`, `pull_request`, `required_status_checks`.

**Consequences once active**
1. Nobody, the owner included, can push to `main` directly, force-push it or delete it. No bypass list: an emergency fix also goes through a PR with a green `pr-gate`. (To undo: `gh api --method DELETE repos/CarlosOlles/vinyl-shop-qa-showcase/rulesets/<id>`, or set `enforcement` to `disabled` in the UI.)
2. A PR merges only when `pr-gate` (from GitHub Actions) is green and the branch is up to date with `main`. After each merge, other open PRs must be updated (Update branch / rebase) and wait for a new run (about the length of `build-and-smoke`) before reviewers can merge. Reviewers keep using `gh pr merge <n> --squash --delete-branch`, never `--admin`.
3. No approving review is required (single maintainer). If you want a required approval instead, it needs a bypass entry for you, which the card rules out.
4. Only squash merges are allowed on `main` (already the repo setting).

**Verification after applying (needs approval too, since it pushes and opens a throwaway PR):**
- `git push origin HEAD:main` from a throwaway commit: expect rejection (`GH013: Repository rule violations`); nothing lands.
- A throwaway PR with a deliberately failing change (e.g. a Prettier violation in `frontend/`) shows `pr-gate` failed and the merge blocked; fixing it turns the gate green and makes it mergeable; then close the PR without merging and delete the branch.

**Options**
- A (recommended): approve applying `main.json` as is, plus the two verification steps by the worker.
- B: the owner applies it personally with the command above, then the worker runs the verification.
- C: change something first (e.g. require 1 approval, target `~DEFAULT_BRANCH`, allow other merge methods).

## Owner answer and verification (2026-12-16)

**Owner answer** (in chat, relayed by the orchestrator, 2026-12-16): "Worker applies, verifies" (option A).

**Applied:** `gh api --method POST ... rulesets --input .github/rulesets/main.json` returned ruleset id **29684569**, name "Protect main", `enforcement: active`. `gh api repos/CarlosOlles/vinyl-shop-qa-showcase/rules/branches/main` lists `deletion`, `non_fast_forward`, `pull_request` (squash only, 0 approvals) and `required_status_checks` (`pr-gate`, `integration_id` 15368, strict), all from ruleset 29684569. GitHub also added the preview parameter `require_extra_approval_for_unattributed_changes: true` to `pull_request` (documented default); it did not block the green throwaway PR below.

**1. Direct push rejected.** Throwaway commit `a344a4e` (empty change on top of `origin/main` `ca29c37`, built with `git commit-tree`, nothing checked out) pushed as `git push origin a344a4e:refs/heads/main`:

```
remote: error: GH013: Repository rule violations found for refs/heads/main.
remote: - Changes must be made through a pull request.
remote: - Required status check "pr-gate" is expected.
 ! [remote rejected] a344a4e... -> main (push declined due to repository rule violations)
```

`origin/main` stayed at `ca29c37`.

**2. Failing PR blocked, green PR mergeable.** Throwaway PR #23 (branch `test/14b-throwaway-failing`, new file `frontend/src/shared/throwaway14b.ts`):
- `26dee16`, deliberate Prettier violation: run 49777894079, `frontend-lint` failed, `build-and-smoke` skipped, `pr-gate` **failed**; `mergeStateStatus: BLOCKED`.
- `bb8b7aa`, partial fix (still double quotes, the project uses `singleQuote`): run 49778078930, `pr-gate` failed again; `BLOCKED`.
- `6f57d10`, correctly formatted: run 49778230936, all four jobs passed, `pr-gate` **passed**; `mergeStateStatus: CLEAN`.
- PR #23 closed unmerged, remote branch deleted (there was never a local branch). Nothing reached `main`.
- I did not try to merge the blocked PR (`gh pr merge`): auto mode denied that step. `mergeStateStatus` (BLOCKED, then CLEAN) is GitHub's own mergeability verdict.

## Review (round 1, reviewer, 2026-12-16): APPROVED

**Scope checked:** `git diff --name-only main...HEAD` lists only `README.md`, `.github/rulesets/main.json`, `.github/rulesets/README.md` and this card (lane moves). No secrets in the diff.

**Acceptance criteria**
- Protection via ruleset: the live ruleset (`gh api repos/CarlosOlles/vinyl-shop-qa-showcase/rulesets/29684569`) matches `main.json` field by field: target `refs/heads/main`, `enforcement: active`, `bypass_actors: []`, `current_user_can_bypass: never`; rules `deletion`, `non_fast_forward`, `pull_request` (squash only, 0 approvals), `required_status_checks` with only `pr-gate` (`integration_id` 15368) and `strict_required_status_checks_policy: true`. The only extra fields are GitHub defaults (`require_extra_approval_for_unattributed_changes: true`, empty `required_reviewers`); the first is documented in `.github/rulesets/README.md`. Met.
- `pr-gate` is the job name in `.github/workflows/pr.yml` (`needs` every other job, `if: always()`), so other jobs can change without touching the ruleset. Met.
- Force-push and deletion blocked, no bypass list. Met.
- README "How changes land" states the protection is active and links the ruleset and its explanation; the obsolete "starts at Task 14b" / "required reviews" sentence is gone. Met.

**Verification evidence:** direct push rejected with GH013 (step 1 above); `origin/main` still `ca29c37` (checked after `git fetch`). Throwaway PR #23: failing `pr-gate` gave `mergeStateStatus: BLOCKED`, green gave `CLEAN`; closed unmerged. Merging the blocked PR was not attempted; GitHub's mergeability verdict is acceptable evidence. Met.

**Tests:** no code change. `main.json` parses as JSON (`node -e JSON.parse`). PR #22 checks on head `1c6b9f2`, run 49779241383: actionlint, frontend-lint, build-and-smoke, pr-gate all SUCCESS (4/4); PR `MERGEABLE` / `CLEAN` before this review commit.

**Findings**
- FYI: the settings exception "Until branch protection exists (Task 14b), the reviewer squash-merges once local verification passes..." is now obsolete; it lives in `tasks/orchestration/settings.md`, outside this task's ownership, so the orchestrator should retire it.
- FYI: with `strict` on, every merge makes other open PRs stale; they need "Update branch" and a fresh green run before merging (documented in both READMEs).

No blocking issues.
