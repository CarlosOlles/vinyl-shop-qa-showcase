# Checkpoint C11: accounts and carts (after Tasks 109–116)

**Priority:** HIGH

[tag:phase-5] [tag:checkpoint] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms that accounts are safe enough and that anonymous shopping still works, before orders are built on them. The worker runs every check below and records the evidence in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself.

**Acceptance criteria:**
- [ ] `./gradlew build`, every API test and every Playwright test pass on `main`, with no test skipped.
- [ ] In the browser: sign up, log in with a cart, log out, Back after logging out, and shopping without an account.
- [ ] A security review of Tasks 111 to 116 (skill `security-and-hardening`) has no open finding that is high or critical, and its other findings are in the card.
- [ ] A nightly on `main` with these changes is green, mutation and coverage included.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** 109, 110, 111, 112, 113, 114, 115, 116

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS
