# Task 40: Pages over HTTP smoke on the running stack

**Priority:** MEDIUM

[tag:phase-1] [tag:api-tests] [tag:XS]

**Description:** Follow-up 1 from checkpoint C2. Today the three frontend pages are checked only by `StaticFrontendTest`, which uses MockMvc against a Spring context. Nothing requests them over HTTP from the running Compose stack, so a broken image (for example a Dockerfile that drops `static/`, or a proxy or base-path change) would still pass `pr-gate`. Add the cheapest check that hits the real stack: a `@Tag("smoke")` test in `api-tests/` (REST Assured, already run by `build-and-smoke` in `pr.yml`) asserting that the pages are served. Rendering and behaviour stay with Playwright (Tasks 31–32).

**Acceptance criteria:**
- [x] A smoke test in `api-tests/` asserts `200` and a `text/html` content type for `/`, `/record.html` and `/cart.html` on the running app, and that each body contains its page `<title>` (`Catalogue | Vinyl Shop`, `Record | Vinyl Shop`, `Cart | Vinyl Shop`).
- [x] One case asserts an unknown page (e.g. `/does-not-exist.html`) returns `404`: no catch-all fallback (ADR 0005).
- [x] The class header follows the documentation standard (layer, risk, why this layer, real vs mocked) and explains how this differs from `StaticFrontendTest`.
- [x] It runs in `./gradlew :api-tests:apiSmokeTest`, so `pr.yml` picks it up with no workflow change.

**Verification:**
- [x] With the Compose stack up (`docker compose up --build -d --wait`): `./gradlew :api-tests:apiSmokeTest` passes and the new tests are in the JUnit report.
- [x] Each assertion was seen failing at least once (e.g. a wrong title or path), then reverted.
- [ ] `pr-gate` is green on the task PR.

**Dependencies:** 09

**Parent:** None

**Children:** None

**Files likely touched:**
- `api-tests/src/test/java/io/github/carlosolles/vinylshop/apitests/FrontendPagesSmokeTest.java` (new)

**Estimated scope:** XS

## Handoff (round 1, backlog-worker)

**Implementation:** new `FrontendPagesSmokeTest` (`@Tag("smoke")`, REST Assured over real HTTP). A `@ParameterizedTest` with a `@CsvSource` covers `/`, `/record.html` and `/cart.html`: status `200`, `ContentType.HTML` and `<title>...</title>` in the body. `/` stays a path of its own because it reaches `index.html` through Spring Boot's welcome page. `unknownPageIsNotFound()` asserts `404` for `/does-not-exist.html` (no fallback, ADR 0005). The class header gives the layer, the risk, why this layer and what is real or mocked, and how the test differs from `StaticFrontendTest` (MockMvc on the test classpath compared with the shipped jar in its container behind the real network).

**Files changed:**
- `api-tests/src/test/java/io/github/carlosolles/vinylshop/apitests/FrontendPagesSmokeTest.java` (new)
- this card (lane moves, checkboxes, handoff)

**Tests and results (2026-12-16, local, Docker engine 29.10.2):**
- `docker compose up --build -d --wait`: postgres and app healthy.
- `./gradlew :api-tests:apiSmokeTest`: BUILD SUCCESSFUL, 5/5 passed. JUnit report `TEST-...FrontendPagesSmokeTest.xml` has 4 test cases (`"/" serves "Catalogue | Vinyl Shop"`, `"/record.html" ...`, `"/cart.html" ...`, `unknownPageIsNotFound()`), and `HealthSmokeTest` has 1.
- Each assertion was seen failing, then reverted (diff against the saved original was empty, and the final run was green): wrong title `Records | Vinyl Shop` gave 1 failure; wrong path `/carts.html` gave 1 failure (404); content type `JSON` gave 3 failures; existing page `/cart.html` as the unknown page gave 1 failure (200).
- `./gradlew :api-tests:build`: BUILD SUCCESSFUL (compiles; the plain `test` task stays disabled).
- `docker compose down` (without `-v`) afterwards. Only this worker's stack was running, so no other containers were touched.
- PR: https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/26. `pr-gate` was green on the first push (run 49818413695: actionlint, frontend-lint, build-and-smoke and pr-gate all pass). The Verification box stays for the reviewer to tick on the final head.

**Skills used:** none invoked beyond the project's conventions (the test follows the existing `HealthSmokeTest` pattern). REST Assured `contentType(ContentType.HTML)` matches `text/html` with any charset.

**Decisions:** a parameterized test rather than three methods, so each page shows up as its own JUnit case named by path and title. Comma is the CSV delimiter because the titles contain `|`.

**Documentation:** no change needed. The command (`./gradlew :api-tests:apiSmokeTest`) is unchanged and already in CLAUDE.md; `pr.yml` already runs it in `build-and-smoke`; the class header documents the test.

**Remaining issues:** none.
