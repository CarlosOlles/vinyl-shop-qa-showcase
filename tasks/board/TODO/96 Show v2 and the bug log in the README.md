# Task 96: Show v2 and the bug log in the README

**Priority:** MEDIUM

[tag:phase-4] [tag:docs] [tag:S]

**Description:** The README is what a recruiter reads. Task 103 already shows the features, tests and numbers of v2. What is left is the story of a simulated bug, the bug log with its first rows, and the changelog.

**Acceptance criteria:**
- [ ] One of the bugs is told in the README from the red nightly to the fix with real links.
- [ ] `docs/bug-log.md` has a row for each simulated bug, and every link in it works.
- [ ] `CHANGELOG.md` has the changes of v2, simulated bugs included.

**Verification:**
- [ ] Every new number and claim was checked against the repository or a run, and the card says how.
- [ ] `pr-gate` is green.

**Dependencies:** 93, 95, 103

**Parent:** None

**Children:** None

**Files likely touched:**
- `README.md`, `docs/images/`
- `docs/bug-log.md` (corrections only)
- `CHANGELOG.md`

**Estimated scope:** S

**Notes:**
- The status at the top of the README says that v2 is finished but not released. Task 97 changes it when v2.0.0 is out.
- Reports are deleted after 30 days: keep what the story needs as text or as an image.
