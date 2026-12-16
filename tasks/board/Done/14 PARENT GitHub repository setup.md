## Aggregate review (reviewer, 2026-12-16): APPROVED

**Children and links**
- Reciprocal links hold: this card lists children 14a and 14b; both cards name `Parent: 14`.
- 14a is in `tasks/board/Done/` with an `APPROVED` review (2026-12-15) and landed as `8b9b286`. 14b is in `tasks/board/Done/` with an `APPROVED` review (2026-12-16) and landed as `b52df49`. Both cards hold their validation evidence.

**Acceptance intent, checked against the live repository (2026-12-16)**
- *Public repo from the second commit on, squash-only, secret push protection.* `gh repo view` returns `PUBLIC`, `squashMergeAllowed: true`, `mergeCommitAllowed: false`, `rebaseMergeAllowed: false`, `deleteBranchOnMerge: true`. `security_and_analysis` shows `secret_scanning` and `secret_scanning_push_protection` both `enabled`. On `origin/main`, `5a85326` (GitHub's initial commit) and `8772363` (Task 01 bootstrap, the documented exception) are the only commits without a PR. Every later commit is a squash-merged task commit. Met.
- *`main` only changes through PRs with `pr-gate` green.* Ruleset 29684569 is `enforcement: active` on `refs/heads/main`, with `bypass_actors: []` and `current_user_can_bypass: never`. Its rules are `deletion`, `non_fast_forward`, `pull_request` (squash only) and `required_status_checks` (`pr-gate` only, `integration_id` 15368, strict). `rules/branches/main` lists exactly those four rules, all from 29684569. `pr-gate` is the aggregating job in `.github/workflows/pr.yml`. The 14b card records the evidence that a direct push is rejected (GH013) and that a red `pr-gate` blocks a merge (throwaway PR #23). Met.
- README "How changes land" describes the merge settings, secret scanning and the active ruleset. Met.

**Residual work:** none.
- 14a left the Projects board private. The owner decided on 2026-12-15 to keep it private, as recorded in `tasks/orchestration/settings.md`.
- 14b flagged that the "merge before branch protection exists" settings exception was obsolete. The settings file now reads "Since Task 14b ... main is protected", so that has been handled.

**Tests:** this card makes no code change. The checks above ran live with `gh` and `git fetch`. The merge depends on this PR's `pr-gate` run.

**Findings:** none blocking.
- FYI: `tasks/plan.md` leaves every task unticked, including finished ones. That is the existing convention and lies outside this card's ownership.

---

# Task 14 (parent): GitHub repository setup

[tag:phase-0] [tag:human]

**Description:** Aggregation-only parent. Split so the repository is configured right after Task 01: every later change then goes through a branch and a pull request, and branch protection is switched on as soon as the `pr-gate` check exists. The repo itself was created by the owner (public, MIT; D8).

**Acceptance intent:**
- The project lives in the public GitHub repo from the second commit on, with squash-only merges and secret push protection.
- `main` only changes through PRs with `pr-gate` green.

**Dependencies:** None (see children)

**Parent:** None

**Children:** 14a, 14b

**Estimated scope:** Parent: no work of its own. Closed when both children are `Done` and an aggregate review approves it.
