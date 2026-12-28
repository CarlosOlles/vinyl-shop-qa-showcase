# Task 119: Read the orders through the API

**Priority:** HIGH

[tag:phase-5] [tag:backend] [tag:api] [tag:S]

**Issue:** #169

**Description:** A customer reads their own orders: a list in pages and the detail of one.

**Acceptance criteria:**
- [ ] The list has the newest order first, with the page envelope of the conventions, and only the orders of that customer.
- [ ] The detail has the lines, the address and the amounts as they were when the order was placed.
- [ ] An order of another customer and one that does not exist get the same 404. Without a login it is a 401.
- [ ] These answers are not kept by the browser cache.

**Verification:**
- [ ] `./gradlew build` passes, and `apiRegressionTest` passes against the stack.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 118

**Parent:** None

**Children:** None

**Files likely touched:**
- The controller, service and repository of orders, and their tests
- The API test class of orders
- `docs/openapi.yaml`, `docs/api-conventions.md`, `docs/traceability.md`

**Estimated scope:** S

**Notes:**
- `CartNoStoreFilter` only covers `/api/carts`.
