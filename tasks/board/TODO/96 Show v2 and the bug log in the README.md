# Task 96: Show v2 and the bug log in the README

**Priority:** MEDIUM

[tag:phase-4] [tag:docs] [tag:S]

**Description:** The README is what a recruiter reads. Task 103 already shows the features, tests and numbers of v2, and Task 104 tells the story of a simulated bug. What is left is to check the bug log with all its rows, and the changelog.

**Acceptance criteria:**
- [ ] `docs/bug-log.md` has a row for each simulated bug, and every link in it works.
- [ ] `CHANGELOG.md` has the changes of v2, simulated bugs included.

**Verification:**
- [ ] Every new number and claim was checked against the repository or a run, and the card says how.
- [ ] `pr-gate` is green.

**Dependencies:** 93, 95, 103, 104

**Parent:** None

**Children:** None

**Files likely touched:**
- `README.md` (only if a link or a number is no longer right)
- `docs/bug-log.md` (corrections only)
- `CHANGELOG.md`

**Estimated scope:** S

**Notes:**
- The status at the top of the README says that v2 is finished but not released. Task 97 changes it when v2.0.0 is out.
