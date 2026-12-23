# Task 61: Roll back a deployment

**Priority:** MEDIUM

[tag:phase-2] [tag:ci] [tag:docs] [tag:human] [tag:S]

**Description:** A deployment needs a known way back before it is needed. Every version is an image with its commit as the tag, so going back is deploying an earlier one with the same workflow and the same smoke tests.

**Acceptance criteria:**
- [ ] `deploy.yml`, started by hand with an earlier commit, deploys that image without building it, waits for it and runs the smoke tests. A commit without an image fails before Render is called.
- [ ] `docs/deployment.md` says when to go back, how, and how to return to the newest version. It also covers Render's own rollback button.
- [ ] It gives the rule for migrations: the database never goes back, so each migration must work with the version before it.

**Verification:**
- [ ] A real rollback to an earlier version and back to the newest is done once, with the owner's agreement; both runs and their durations are in the card.
- [ ] The document says what happens when an older app finds a newer migration in the database, checked with a test or a local run, not assumed.

**Dependencies:** 60

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/deploy.yml`
- `docs/deployment.md`

**Estimated scope:** Small
