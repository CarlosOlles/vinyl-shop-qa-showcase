# Task 30: API E2E suite with REST Assured

**Priority:** MEDIUM

[tag:phase-1] [tag:api-tests] [tag:M]

**Description:** End-to-end API tests against the running app: full flows and error codes, every response validated against `docs/openapi.yaml`, tagged `smoke` or `regression`.

**Acceptance criteria:**
- [ ] Flows: search → add to cart → change quantity → total; filters + pagination; error codes (400/404).
- [ ] OpenAPI response validation filter on every request.
- [ ] Error responses (400/404) also assert the Problem Details fields explicitly (`title`, `status`, `detail`, `instance`; `docs/api-conventions.md` section 7): the `ProblemDetail` schema in the baseline requires none of them, so schema validation alone accepts `{}` (found in the review of Task 23).
- [ ] Each test creates its own data (new cart) and does not depend on order.
- [ ] `smoke` tag on one happy-path test per area (catalogue list, record detail, cart add → total), run on every PR; everything else is `regression` (nightly).

**Verification:**
- [ ] With the Compose stack up: `./gradlew :api-tests:apiSmokeTest` and `apiRegressionTest` pass.

**Dependencies:** 09, 22, 23, C4

**Parent:** None

**Children:** None

**Files likely touched:**
- `api-tests/src/test/java/.../CatalogueApiTest.java`
- `api-tests/src/test/java/.../CartApiTest.java`
- `api-tests/src/test/java/.../support/OpenApiValidation.java`

**Estimated scope:** Medium
