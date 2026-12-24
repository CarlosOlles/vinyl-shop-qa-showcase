# Task 92: Simulated bug: record repeated across pages

**Priority:** MEDIUM

[tag:phase-4] [tag:simulated-bug] [tag:backend] [tag:human] [tag:S]

**Description:** A refactor breaks the pages of a result that is sorted and filtered at the same time: one record appears on two pages and another one is missing. Sorting alone and filters alone still work.

**Acceptance criteria:**
- [ ] In a throwaway worktree, the full regression fails because of the API regression test that walks every page, five times out of five, and everything that `pr.yml` runs passes.
- [ ] The owner has said yes to merging this known bug into `main`.
- [ ] The pull request looks like normal work, removes or weakens no test, and is merged with `pr-gate` green. This card, not the pull request, says that the bug is on purpose.

**Verification:**
- [ ] The card has the runs of both suites with the bug, before the merge.
- [ ] The next nightly on `main` is red because of it, and the card has its link.

**Dependencies:** 88, 89, 90, 91

**Parent:** None

**Children:** None

**Files likely touched:**
- `CatalogueService.java` or `RecordRepository.java`

**Estimated scope:** S

**Notes:**
- Stops with `NEEDS-OWNER` before the merge. Task 93 takes it out again; merge nothing else in between.
- If a fast test catches it, do not weaken that test. Say so and propose another bug.
- Use the scheduled nightly, so that the time to detection is real.
