# Checkpoint C1: Backend foundation (after Tasks 01–05)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-0] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms the backend foundation works before the frontend is packaged into it. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Task 07 depends on it.

**Acceptance criteria:**
- [ ] `./gradlew build` passes, including the Testcontainers integration test.
- [ ] App runs locally against Compose PostgreSQL; `/actuator/health` is `UP`.
- [ ] No secrets in the repository (history included).
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** 01, 02, 03, 04, 05

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS
