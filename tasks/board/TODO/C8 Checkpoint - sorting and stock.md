# Checkpoint C8: sorting and stock (after Tasks 80–84)

**Priority:** HIGH

[tag:phase-4] [tag:checkpoint] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms that sorting and stock control work together with everything of v1, before discounts change the total of the cart. The worker runs every check below and records the evidence in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself.

**Acceptance criteria:**
- [ ] `./gradlew build`, every API test and every Playwright test pass on `main`, with no test skipped.
- [ ] In the browser: each order with a search, filters and several pages; a sold out record; more copies than the stock.
- [ ] A nightly on `main` with these changes is green, mutation and coverage included.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** 80, 81, 82, 83, 84

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS
