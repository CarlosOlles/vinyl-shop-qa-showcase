# Task 14b: Protect main with the PR check

**Priority:** HIGH

[tag:phase-0] [tag:human] [tag:XS]

**Description:** Turn on branch protection for `main` once `pr.yml` exists, so no change (human or agent) can land without a pull request and a green PR pipeline. Free on a public repo (D8).

**Acceptance criteria:**
- [ ] `main` protected (branch protection rule or ruleset): changes only through PRs; the `pr-gate` job from `pr.yml` is the only required status check, so later restructuring of the other jobs (Task 34) does not break protection; branches must be up to date before merging.
- [ ] Force-push and deletion of `main` blocked; no bypass list (the owner goes through PRs too).
- [ ] README updated: protection is active from this point on.

**Verification:**
- [ ] A direct push to `main` is rejected.
- [ ] A PR with a failing `pr-gate` cannot be merged; a green one can.

**Dependencies:** 10, 14a

**Parent:** 14

**Children:** None

**Files likely touched:**
- `README.md`
- GitHub settings

**Estimated scope:** XS
