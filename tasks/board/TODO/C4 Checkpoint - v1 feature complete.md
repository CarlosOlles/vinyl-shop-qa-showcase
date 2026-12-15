# Checkpoint C4: v1 feature complete (after Tasks 21–27)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-1] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms the v1 shop works end to end before the contract and E2E layers are written against it. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Tasks 28, 30, 31 and 33 depend on it.

**Acceptance criteria:**
- [ ] Backend and frontend tests pass.
- [ ] In the browser: search, filter, detail, cart (add, change quantity, remove, total, reload, moving between pages) all work.
- [ ] OpenAPI baseline committed and the breaking-change check passes.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C3, 21, 22, 23, 24, 25, 26, 27

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS
