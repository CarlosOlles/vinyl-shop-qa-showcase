# Task 127: Simulated bug: first bug of v3 for the nightly

**Priority:** MEDIUM

[tag:phase-5] [tag:simulated-bug] [tag:human] [tag:S]

**Description:** The first of the two bugs that only the full regression finds. Task 124 chooses it with the owner and gives this card its real title.

**Acceptance criteria:**
- [ ] The trial of `docs/simulated-bugs.md` is in the card: every check of the pull request passes, and the expected regression test fails five times out of five.
- [ ] The owner has said yes to the merge of this pull request with its known bug, and the card has the date and the answer.
- [ ] The title of the pull request and the subject of its commit start with `BUG ON PURPOSE:`.
- [ ] The scheduled nightly is red because of this bug. It was not started by hand.

**Verification:**
- [ ] The card has the link to the red nightly and the test that failed.

**Dependencies:** 125, 126

**Parent:** None

**Children:** None

**Files likely touched:**
- The code that Task 124 names
- This card (it reaches `main` with the fix)

**Estimated scope:** S

**Notes:**
- Stops with `NEEDS-OWNER` before the merge.
- Nothing else is merged until the fix, updates of dependencies included.
- If the nightly stays green or fails for another reason, the pull request is reverted.
