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
