# Task 89: Simulated bug: accents in the search

**Priority:** MEDIUM

[tag:phase-4] [tag:simulated-bug] [tag:backend] [tag:S]

**Description:** A refactor of the search query applies `unaccent` to the column and forgets the search term. Searching with an accent finds nothing.

**Acceptance criteria:**
- [ ] The pull request looks like normal work, and `pr-gate` goes red because of the search tests against PostgreSQL (`RecordSearchTest`). The card has the link to the red run and the first test that failed at the lowest layer, also if it is another one.
- [ ] The bug is fixed in the same pull request, without changing the test that caught it. Only the green version is merged.
- [ ] `docs/bug-log.md` has its row: what caught it, `PR`, and the time from the push to the red check.

**Verification:**
- [ ] The final diff against `main` has the refactor without the bug, or only the row and this card.
- [ ] No test was removed, skipped or weakened.
- [ ] `pr-gate` is green.

**Dependencies:** 88, C9

**Parent:** None

**Children:** None

**Files likely touched:**
- `RecordSpecifications.java`
- `docs/bug-log.md`

**Estimated scope:** S

**Notes:**
- The bug never reaches `main`.
- If the pull request stays green, stop: that is a missing test, and it is a finding.
