# Checkpoint C2: Phase 0 complete (after Tasks 06–14b and 39)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-0] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms the foundation, the PR gate and the written strategy before any feature work. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Tasks 15 and 16 depend on it.

**Acceptance criteria:**
- [ ] `docker compose up --build` serves the frontend pages at `/`, `/record.html` and `/cart.html` and the API health at `/actuator/health`.
- [ ] `pr.yml` runs green on a real PR and `pr-gate` is required for merging.
- [ ] `docs/test-strategy.md` v1, ADRs 0001–0006 and `CONSTRAINTS.md` exist and are approved.
- [ ] The v1 user story issues exist and are on the Projects board.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C1, 06, 07, 08, 09, 10, 11, 12, 13, 14, 39

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS
