# Task 94: Simulated bug: wrong order shown after Back

**Priority:** MEDIUM

[tag:phase-4] [tag:simulated-bug] [tag:frontend] [tag:human] [tag:S]

**Description:** A tidy-up of the filter form drops what keeps the sort control right after the Back button. The control shows one order and the results have another. It takes the place of the bug of the year without a lower bound, which a unit test catches today.

**Acceptance criteria:**
- [ ] In a throwaway worktree, the full regression fails because of the UI regression test of the control after going back, five times out of five, and everything that `pr.yml` runs passes.
- [ ] The owner has said yes to merging this known bug into `main`.
- [ ] The pull request looks like normal work, removes or weakens no test, and is merged with `pr-gate` green. This card, not the pull request, says that the bug is on purpose.

**Verification:**
- [ ] The card has the runs of both suites with the bug, before the merge.
- [ ] The next nightly on `main` is red because of it, and the card has its link.

**Dependencies:** 93

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/components/filters.ts`

**Estimated scope:** S

**Notes:**
- Stops with `NEEDS-OWNER` before the merge. Task 95 takes it out again; merge nothing else in between.
- If a fast test catches it, do not weaken that test. Say so and propose another bug.
- Use the scheduled nightly, so that the time to detection is real.
