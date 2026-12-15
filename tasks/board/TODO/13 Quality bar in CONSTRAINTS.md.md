# Task 13: Quality bar in CONSTRAINTS.md

**Priority:** HIGH

[tag:phase-0] [tag:human] [tag:S]

**Description:** Record the project's quality bar as a written contract with the `constraint-driven-development` skill (interview with the owner), so no later change can quietly lower it: no skipped tests, no `waitForTimeout`, coverage and mutation thresholds, documentation headers on tests.

**Acceptance criteria:**
- [ ] `CONSTRAINTS.md` lists each dimension, its threshold and how it is enforced (CI step, review checklist).
- [ ] Thresholds agreed with the owner (defaults proposed where there is no number in mind).
- [ ] `CLAUDE.md` points to `CONSTRAINTS.md`.

**Verification:**
- [ ] Manual check: owner approves the document.

**Dependencies:** 01, 14a

**Parent:** None

**Children:** None

**Files likely touched:**
- `CONSTRAINTS.md`
- `CLAUDE.md`

**Estimated scope:** Small
