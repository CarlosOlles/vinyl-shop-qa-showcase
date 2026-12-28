# Checkpoint C12: v3 feature complete (after Tasks 117–123)

**Priority:** HIGH

[tag:phase-5] [tag:checkpoint] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms that v3 works as a whole before any bug is put into it. The worker runs every check below and records the evidence in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself.

**Acceptance criteria:**
- [ ] `./gradlew build`, every API test and every Playwright test pass on `main`, with no test skipped.
- [ ] In the browser: a purchase from the search to the order page with a discount code; an order that is refused for its stock and one for its total; the order history; the wishlist.
- [ ] A nightly on `main` with these changes is green, mutation and coverage included, and `pr.yml` stays below its limit of 15 minutes.
- [ ] Every scenario of the four stories has its tests in `docs/traceability.md`.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C11, 117, 118, 119, 120, 121, 122, 123

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS
