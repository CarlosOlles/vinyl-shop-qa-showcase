# Task 14a: Configure the GitHub repository

**Priority:** HIGHEST

[tag:phase-0] [tag:human] [tag:XS]

**Description:** The public repo already exists (created by the owner, MIT; D8). Configure it so every later task is delivered as its own branch and squash-merged pull request, and so a secret can never be pushed by mistake. Changing settings is outward-facing, so the owner confirms before anything is changed (owner does it, or Claude with `gh` after confirmation).

**Acceptance criteria:**
- [ ] Merge settings: squash merge only (merge commits and rebase merges disabled), branches deleted automatically after merge.
- [ ] Secret scanning and push protection enabled.
- [ ] GitHub Projects board created (Backlog → In progress → In review → Done) for the product user stories (Task 39).
- [ ] README notes that branch protection starts at Task 14b.

**Verification:**
- [ ] `gh repo view --json visibility,squashMergeAllowed,mergeCommitAllowed,rebaseMergeAllowed,deleteBranchOnMerge` shows `PUBLIC`, `true`, `false`, `false`, `true`.
- [ ] `gh api repos/CarlosOlles/vinyl-shop-qa-showcase --jq .security_and_analysis` shows secret scanning and push protection enabled.

**Dependencies:** 01

**Parent:** 14

**Children:** None

**Files likely touched:**
- `README.md`
- GitHub settings

**Estimated scope:** XS
