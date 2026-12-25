# Checkpoint C9: v2 feature complete (after Tasks 85–87)

**Priority:** HIGH

[tag:phase-4] [tag:checkpoint] [tag:human] [tag:XS]

**Description:** Verification gate. The simulated bugs only prove something if everything was green before them, so v2 has to be finished and correct first. The worker runs every check below and records the evidence in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself.

**Acceptance criteria:**
- [ ] `./gradlew build`, every API test and every Playwright test pass on `main`, with no test skipped.
- [ ] In the browser: a percentage code, a fixed code, an expired code, and a code with sorting, filters and the stock limit in the same visit.
- [ ] The last two nightlies on `main` are green, and the three stories have a test for every scenario in `docs/traceability.md`.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C8, 85, 86, 87

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS
