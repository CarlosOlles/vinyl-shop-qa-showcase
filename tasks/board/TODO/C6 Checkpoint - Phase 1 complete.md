# Checkpoint C6: Phase 1 complete (after Tasks 34–38)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-1] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms Phase 1 is done before Phase 2 (deployment) is planned. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Phase 2 tasks will depend on it.

**Acceptance criteria:**
- [ ] `pr.yml` green and required; `nightly.yml` green on a manual run.
- [ ] Allure report with history on GitHub Pages; Slack message received.
- [ ] Traceability, triage guide and bug log in place.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C5, 34, 35, 36, 37, 38

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS
