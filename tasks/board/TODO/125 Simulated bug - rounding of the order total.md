# Task 125: Simulated bug: rounding of the order total

**Priority:** MEDIUM

[tag:phase-5] [tag:simulated-bug] [tag:S]

**Description:** A tidy-up of the amounts of an order uses floating-point numbers, and some totals are wrong by a cent.

**Acceptance criteria:**
- [ ] A pull request that looks like normal work contains the bug, and its run is red. The card has the link to the run, the test that failed, its layer and its message.
- [ ] The bug is corrected in the same pull request, in a new commit, and no test is changed to make it pass.
- [ ] `docs/bug-log.md` has its row, with the time to detection.

**Verification:**
- [ ] The unit tests of the amounts of an order fail in `build-and-smoke`. If another test fails first, the card and the log say so.
- [ ] The merged version does not have the bug: it is tried by hand.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 124

**Parent:** None

**Children:** None

**Files likely touched:**
- The class of the amounts of an order (Task 117)
- `docs/bug-log.md`

**Estimated scope:** S

**Notes:**
- Follow `docs/simulated-bugs.md`.
- Task 124 may change this bug. If so, it corrects this card and its title first.
