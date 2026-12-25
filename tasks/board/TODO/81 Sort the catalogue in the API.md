# Task 81: Sort the catalogue in the API

**Priority:** HIGH

[tag:phase-4] [tag:backend] [tag:api] [tag:M]

**Issue:** #131

**Description:** `GET /api/records` accepts an order: price and year in both directions, and newest first. It combines with the search, the filters and the pages. Without it, the order stays the one of today.

**Acceptance criteria:**
- [ ] Each order returns the records as `docs/api-conventions.md` says, combined with the search and the filters. Without `sort`, the answer is the same as before.
- [ ] Walking every page of any order returns every record exactly once, also when many records share the price or the year.
- [ ] An unknown value is a 400 with Problem Details. An empty one is the default order, like an empty filter.
- [ ] Each rule has a test at the lowest layer that can catch it. An API regression test walks every page of a sorted result.
- [ ] `docs/openapi.yaml` is updated on purpose, and the change is not breaking.

**Verification:**
- [ ] `./gradlew build` passes, and `apiRegressionTest` passes against the stack.
- [ ] `./gradlew :app:pitest` stays at or above its threshold.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 79

**Parent:** None

**Children:** None

**Files likely touched:**
- `CatalogueService.java`, `RecordController.java`, and a type for the order in `domain`
- Their tests, and `CatalogueApiTest.java`
- `docs/openapi.yaml`, `docs/api-conventions.md`, `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- The order must not depend on the collation of the database (see `CATALOGUE_ORDER`). Price, year and id do not.
- Say in the handoff which layer tests "sorted, filtered and more than one page" together, and why. Card 92 needs to know it. Do not leave out a test to make room for a simulated bug.
