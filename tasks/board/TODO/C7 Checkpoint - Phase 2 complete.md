# Checkpoint C7: Phase 2 complete (after Tasks 57–63)

**Priority:** HIGH

[tag:phase-2] [tag:checkpoint] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms that the shop is deployed and that the pipeline can be trusted before Phase 3 (AI skills) is planned. The worker runs every check below and records the evidence in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here.

**Acceptance criteria:**
- [ ] The public URL shows the shop, and the version it reports is the last commit of `main` that changed the app.
- [ ] The last `deploy.yml` run on `main` is green, with both smoke suites against the public URL.
- [ ] A rollback has been done for real, and its steps are written down.
- [ ] No credential of Neon, Render or the deploy hook is in the repository, its history or the logs of the runs.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C6, 57, 58, 59, 60, 61, 62, 63

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS
