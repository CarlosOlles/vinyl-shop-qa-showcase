# Task 130: Triage and fix the second nightly bug of v3

**Priority:** MEDIUM

[tag:phase-5] [tag:triage] [tag:bug] [tag:S]

**Description:** The nightly is red because of the bug of Task 129. Follow `docs/triage-guide.md` from the failed run to the fix, as if nobody knew the cause.

**Acceptance criteria:**
- [ ] `triage-failure` runs on the failed nightly in a context that does not know about the bug. The card compares its answer with the real cause.
- [ ] After the owner's yes, a bug issue exists with the fields of the form and the label of its category.
- [ ] The fix closes the issue, and the test that failed passes again without changes. If a lower layer could have caught the bug, it has a test now, seen failing before the fix.
- [ ] `docs/bug-log.md` has its row, with the time from the merge to the failed run.

**Verification:**
- [ ] A nightly on `main` after the fix is green, and the card has its link.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 129

**Parent:** None

**Children:** None

**Files likely touched:**
- The file that the triage finds
- A test at a lower layer, if one could have caught it
- `docs/bug-log.md`, `docs/ai-in-qa.md` (the result of the skill)

**Estimated scope:** S

**Notes:**
- Stops with `NEEDS-OWNER` before opening the issue.
