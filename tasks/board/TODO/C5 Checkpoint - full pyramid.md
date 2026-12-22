# Checkpoint C5: Full pyramid (after Tasks 28–33 and 47)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-1] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms every test layer exists and meets the quality bar before it is wired into CI. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Tasks 34 and 38 depend on it.

**Acceptance criteria:**
- [ ] Contract, API E2E and UI E2E suites pass locally against the Compose stack.
- [ ] PIT and coverage meet the `CONSTRAINTS.md` thresholds.
- [ ] No skipped tests, no `waitForTimeout`, every test file has its documentation header.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C4, 28, 29, 30, 31, 32, 33, 47

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS
