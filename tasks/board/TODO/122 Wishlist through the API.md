# Task 122: Wishlist through the API

**Priority:** MEDIUM

[tag:phase-5] [tag:backend] [tag:api] [tag:S]

**Issue:** #170

**Description:** A customer keeps a list of records to buy later.

**Acceptance criteria:**
- [ ] Adding a record twice leaves it once, and removing one that is not there does what the conventions say.
- [ ] The list shows the price and the stock of today, the last one added first. A sold out record can be in it.
- [ ] Each customer only sees and changes their own list. Without a login it is a 401.
- [ ] Each rule has a test at the lowest layer that can catch it.
- [ ] Saving a record again does not move it. A record that does not exist is a 404.

**Verification:**
- [ ] `./gradlew build` passes, and `apiRegressionTest` passes against the stack.
- [ ] `./gradlew :app:pitest` stays at or above its threshold.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** C11

**Parent:** None

**Children:** None

**Files likely touched:**
- A Flyway migration (the next free number)
- The wishlist in `domain`, its repository, service and controller, and their tests
- A new API test class
- `docs/openapi.yaml`, `docs/api-conventions.md`, `docs/traceability.md`

**Estimated scope:** S

**Notes:**
- It can run at the same time as 117 to 119. The second one to merge takes the next number for its migration.
