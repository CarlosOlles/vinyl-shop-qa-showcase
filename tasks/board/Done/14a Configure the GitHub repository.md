# Task 14a: Configure the GitHub repository

> **Owner question (round 1, 2026-12-15, resolved):** the GitHub Projects board could not be created yet.
>
> **Context:** `gh auth status` shows token scopes `gist, read:org, repo, workflow`; `gh project create` needs the `project` scope. Per the dispatch, the worker must not refresh auth itself.
>
> **Already done (owner-approved):** merge settings applied with `gh repo edit --enable-squash-merge --enable-merge-commit=false --enable-rebase-merge=false --delete-branch-on-merge`; verified `PUBLIC, true, false, false, true`. Secret scanning and push protection were already `enabled`. README note about squash-only, secret scanning and branch protection from Task 14b was written.
>
> **Question:** please run `gh auth refresh -s project` and then re-dispatch 14a. Options: (a) refresh the scope (recommended; the worker then creates a user-level project "Vinyl Shop — product user stories" with a Status field Backlog / In progress / In review / Done, links it to the repo, commits, pushes and opens the PR); (b) create the board yourself in the GitHub UI and tell the worker its URL; (c) defer the board to Task 39, which would leave one acceptance criterion unmet here.
>
> **Owner answer (2026-12-15):** option (a). The owner ran `gh auth refresh -s project`, so the token now has the `project` scope. Continue: create the board, verify, then commit, push and open the PR.

**Priority:** HIGHEST

[tag:phase-0] [tag:human] [tag:XS]

**Description:** The public repo already exists (created by the owner, MIT; D8). Configure it so every later task is delivered as its own branch and squash-merged pull request, and so a secret can never be pushed by mistake. Changing settings is outward-facing, so the owner confirms before anything is changed (owner does it, or Claude with `gh` after confirmation).

**Acceptance criteria:**
- [x] Merge settings: squash merge only (merge commits and rebase merges disabled), branches deleted automatically after merge.
- [x] Secret scanning and push protection enabled.
- [x] GitHub Projects board created (Backlog → In progress → In review → Done) for the product user stories (Task 39).
- [x] README notes that branch protection starts at Task 14b.

**Verification:**
- [x] `gh repo view --json visibility,squashMergeAllowed,mergeCommitAllowed,rebaseMergeAllowed,deleteBranchOnMerge` shows `PUBLIC`, `true`, `false`, `false`, `true`.
- [x] `gh api repos/CarlosOlles/vinyl-shop-qa-showcase --jq .security_and_analysis` shows secret scanning and push protection enabled.

**Dependencies:** 01

**Parent:** 14

**Children:** None

**Files likely touched:**
- `README.md`
- GitHub settings

**Estimated scope:** XS

## Handoff (round 1)

**Implementation summary**
- Merge settings applied with `gh repo edit CarlosOlles/vinyl-shop-qa-showcase --enable-squash-merge --enable-merge-commit=false --enable-rebase-merge=false --delete-branch-on-merge`.
- Secret scanning and push protection were already `enabled`. GitHub enables them by default on public repos, so no change was needed.
- GitHub Projects board created: user project #1, "Vinyl Shop — product user stories", https://github.com/users/CarlosOlles/projects/1. I replaced its default Status options (Todo / In Progress / Done) with Backlog → In progress → In review → Done through the GraphQL `updateProjectV2Field` mutation. The board was empty, so no item lost its status. The board is linked to the repository with `gh project link`.
- README, under "How changes land": squash-only merging, branches deleted after merge, secret scanning with push protection, branch protection starting at Task 14b, and a link to the Projects board.

**Files changed:** `README.md`, plus this card, moved TODO → In Progress → To Review.

**Verification (run 2026-12-15)**
- `gh repo view --json visibility,squashMergeAllowed,mergeCommitAllowed,rebaseMergeAllowed,deleteBranchOnMerge` returned `{"deleteBranchOnMerge":true,"mergeCommitAllowed":false,"rebaseMergeAllowed":false,"squashMergeAllowed":true,"visibility":"PUBLIC"}`. Pass.
- `gh api repos/CarlosOlles/vinyl-shop-qa-showcase --jq .security_and_analysis` shows `secret_scanning` and `secret_scanning_push_protection` both `enabled`. Pass.
- The Status field of project #1 has the options Backlog, In progress, In review and Done. The repository's `projectsV2` (GraphQL) lists project #1.
- No build or test command exists yet: the CLAUDE.md "Commands" section is still empty.

**Skills used:** none beyond the worker definition. This is a configuration-only task.

**Decisions**
- The board is a user-level project, because the repo belongs to a user account rather than an organisation.
- The board is still **private**, the `gh project create` default. Making it public was not part of the approval, and the session's permission check declined that action. **Open item for the owner:** a public portfolio probably wants the board public. To do that, run `gh project edit 1 --owner CarlosOlles --visibility PUBLIC` or use the project settings in the UI. Until then, README visitors following the board link get a 404.

**Documentation:** README updated as above. I did not touch `docs/ai-assisted-development.md`: the engineering workflow is unchanged, and the Projects board holds product stories (Task 39), not engineering tasks.

**Remaining issues:** board visibility, see above. Branch protection belongs to Task 14b.

## Review (round 1, 2026-12-15): APPROVED

**Reviewer verification (run independently with `gh`)**
- `gh repo view --json visibility,squashMergeAllowed,mergeCommitAllowed,rebaseMergeAllowed,deleteBranchOnMerge` returned `{"deleteBranchOnMerge":true,"mergeCommitAllowed":false,"rebaseMergeAllowed":false,"squashMergeAllowed":true,"visibility":"PUBLIC"}`. Pass.
- `gh api repos/CarlosOlles/vinyl-shop-qa-showcase --jq .security_and_analysis` shows `secret_scanning` and `secret_scanning_push_protection` both `enabled`. Pass.
- `gh project field-list 1 --owner CarlosOlles`: the Status field options are exactly Backlog, In progress, In review, Done. The project has 0 items. Pass.
- GraphQL `repository.projectsV2` lists project #1, "Vinyl Shop — product user stories", so the board is linked to the repo. Pass.
- README: the new paragraphs are accurate. They cover squash-only merging, automatic branch deletion, secret scanning with push protection, branch protection starting at Task 14b, and the board link with its lanes. Pass.
- Scope: `git diff --name-only main...HEAD` lists only `README.md` and this card's lane move. No changes outside the owned paths, and no secrets in the diff.
- Tests: there is no build or test command yet (the CLAUDE.md "Commands" section is empty), so this configuration-only task has no automated tests to run.
- The reason for leaving `docs/ai-assisted-development.md` unchanged is valid: the engineering workflow did not change.

**Findings**
- None blocking.
- Non-blocking, owner decision: project #1 is still private (`public: false`), so README visitors following the board link get a 404 until the owner runs `gh project edit 1 --owner CarlosOlles --visibility PUBLIC`. The worker recorded this correctly as an open item. The acceptance criteria do not require a public board, and the reviewer did not change it.
