# Checkpoint C3: Catalogue API (after Tasks 15–20)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-1] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms the catalogue API and its conventions before the cart and the frontend build on them. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Tasks 21 and 24 depend on it.

**Acceptance criteria:**
- [ ] `./gradlew build` passes.
- [ ] List, detail, facets, filters and search (including an empty search returning everything) work through `curl` against the Compose stack.
- [ ] API conventions reviewed with the owner.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C2, 15, 16, 17, 18, 19, 20

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS
