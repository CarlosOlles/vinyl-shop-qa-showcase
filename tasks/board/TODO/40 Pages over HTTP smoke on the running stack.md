# Task 40: Pages over HTTP smoke on the running stack

**Priority:** MEDIUM

[tag:phase-1] [tag:api-tests] [tag:XS]

**Description:** Follow-up 1 from checkpoint C2. Today the three frontend pages are checked only by `StaticFrontendTest`, which uses MockMvc against a Spring context. Nothing requests them over HTTP from the running Compose stack, so a broken image (for example a Dockerfile that drops `static/`, or a proxy or base-path change) would still pass `pr-gate`. Add the cheapest check that hits the real stack: a `@Tag("smoke")` test in `api-tests/` (REST Assured, already run by `build-and-smoke` in `pr.yml`) asserting that the pages are served. Rendering and behaviour stay with Playwright (Tasks 31–32).

**Acceptance criteria:**
- [ ] A smoke test in `api-tests/` asserts `200` and a `text/html` content type for `/`, `/record.html` and `/cart.html` on the running app, and that each body contains its page `<title>` (`Catalogue | Vinyl Shop`, `Record | Vinyl Shop`, `Cart | Vinyl Shop`).
- [ ] One case asserts an unknown page (e.g. `/does-not-exist.html`) returns `404`: no catch-all fallback (ADR 0005).
- [ ] The class header follows the documentation standard (layer, risk, why this layer, real vs mocked) and explains how this differs from `StaticFrontendTest`.
- [ ] It runs in `./gradlew :api-tests:apiSmokeTest`, so `pr.yml` picks it up with no workflow change.

**Verification:**
- [ ] With the Compose stack up (`docker compose up --build -d --wait`): `./gradlew :api-tests:apiSmokeTest` passes and the new tests are in the JUnit report.
- [ ] Each assertion was seen failing at least once (e.g. a wrong title or path), then reverted.
- [ ] `pr-gate` is green on the task PR.

**Dependencies:** 09

**Parent:** None

**Children:** None

**Files likely touched:**
- `api-tests/src/test/java/io/github/carlosolles/vinylshop/apitests/FrontendPagesSmokeTest.java` (new)

**Estimated scope:** XS
