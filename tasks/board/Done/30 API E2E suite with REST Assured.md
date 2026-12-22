# Task 30: API E2E suite with REST Assured

**Priority:** MEDIUM

[tag:phase-1] [tag:api-tests] [tag:M]

**Description:** End-to-end API tests against the running app: full flows and error codes, every response validated against `docs/openapi.yaml`, tagged `smoke` or `regression`.

**Acceptance criteria:**
- [x] Flows: search → add to cart → change quantity → total; filters + pagination; error codes (400/404).
- [x] Three more flows, asked for by the owner on 2026-12-22:
  - Search, filters and pagination together: walking every page repeats no record and misses none.
  - The rest of the cart's life: adding the same record twice gives one line with the summed quantity; removing it leaves an empty cart; removing it again is a 404.
  - Two carts at once: changing one never changes the other.
- [x] OpenAPI response validation filter on every request.
- [x] Error responses (400/404) also assert the Problem Details fields explicitly (`title`, `status`, `detail`, `instance`; `docs/api-conventions.md` section 7): the `ProblemDetail` schema in the baseline requires none of them, so schema validation alone accepts `{}` (found in the review of Task 23).
- [x] Each test creates its own data (new cart) and does not depend on order.
- [x] `smoke` tag on one happy-path test per area (catalogue list, record detail, cart add → total), run on every PR; everything else is `regression` (nightly).

**Verification:**
- [x] With the Compose stack up: `./gradlew :api-tests:apiSmokeTest` and `apiRegressionTest` pass.

**Dependencies:** 09, 22, 23, C4

**Parent:** None

**Children:** None

**Files likely touched:**
- `api-tests/src/test/java/.../CatalogueApiTest.java`
- `api-tests/src/test/java/.../CartApiTest.java`
- `api-tests/src/test/java/.../support/OpenApiValidation.java`

**Estimated scope:** Medium

---

## Handoff (round 1, 2026-12-22): ready for review

**History: blocked by a spec defect this suite found, fixed in Task 46 (`3119972`)**
- The defect: `docs/openapi.yaml` describes `ProblemDetail.instance` wrongly
- The spec said `format: uri`, which is an absolute URI. The API answers with a path (`"/api/records/abc"`), which is what `docs/api-conventions.md` section 7 documents and RFC 9457 allows. The API was right and the spec was wrong.
- Effect: a client that validated against the spec rejected every documented 400 and 404. 16 of the 39 tests were red, and all reported the same single error, `validation.response.body.schema.format.uri` on `/instance`.
- No ignore rule was added. The owner chose to correct the spec, Task 46 did it, and the tests passed unchanged after merging `main`.

**Implementation**
- `support/OpenApiValidation`: request spec with the Atlassian filter, against the committed baseline (copied to the test classpath by Gradle). Request errors are ignored only when the API answered 400.
- `support/ProblemDetails`: explicit check of status, content type, `title`, `status`, `detail`, `instance`.
- `CatalogueApiTest`, `CartApiTest`: the flows on the card, including the owner's three, and representative 400/404 cases.
- `OpenApiValidationTest`: canned answers that break the spec must be rejected.

**Files:** `api-tests/build.gradle.kts`, the five Java files above, `gradle/libs.versions.toml` (comment), `CLAUDE.md` (API tests), `docs/test-strategy.md` (new section "API end-to-end tests").

**Acceptance criteria:** all met.

**Tests** (own stack `vinyl-shop-30`, port 8130)
- After merging `main` with Task 46, stack rebuilt: `apiSmokeTest` 8 of 8; `apiRegressionTest` 39 of 39, run twice in a row on the same database; 0 skipped.
- `./gradlew build`: successful, 335 tests in `:app`, 0 failed, 0 skipped.
- The app image still builds from source with the changed Gradle file.
- Seen failing first: 10 of 12 `OpenApiValidationTest` cases with a filter that did nothing.
- The flow tests passed on their first run, because the API already existed, so they were checked with temporary changes: removing any one of the four search conditions fails the page walk, and a wrong expected `instance` fails all four 404 cases tried. The first version used 1955 as the start year, which excluded nothing; it is now 1958.

**Decisions**
- The validator 3.0.0 is built against REST Assured 5.5.7; Gradle resolves 7.0.0 and it works on Java 25 with the OpenAPI 3.0 file.
- The library's `isRequest()` ignore rule is not used: it is true for every message when request and response are validated together, so it would also hide broken 400 bodies. A test covers this.
- `OpenApiValidationTest` needs no app but runs with the regression, because the module's `test` task is off. A pull request that broke the validation itself would be noticed at night.

**Skills used**
- test-driven-development: the validation test seen failing before the filter; temporary changes for the flows.
- incremental-implementation: validation first, then the flows, then the docs, each run in turn.
- source-driven-development: the library's documentation pages answered 404, so its published 3.0.0 source jar was read instead.
- api-and-interface-design: the error contract compared with the spec, which is how the blocker was classified.

**Remaining issues:** none known. Test carts stay in the database, because v1 has no endpoint to delete one.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/61

---

## Review (round 1, 2026-12-22): APPROVED

Reviewed at `19bd3d0` (branch with `main` at `8d344e6`, #60, merged in). No blocking findings.

**Runs** (own stack `vinyl-shop-30`, port 8130, image rebuilt from this branch)
- `./gradlew :api-tests:apiSmokeTest`: 8 of 8. `./gradlew :api-tests:apiRegressionTest`: 39 of 39. 0 skipped.
- `./gradlew build`: successful, `:app:test` 335 of 335, 0 skipped.

**The owner's three flows**: all present, in classes tagged `regression`. Each was checked by breaking the app in a scratch clone and running the full regression against that jar:

| Bug put into the app | Tests that failed |
| --- | --- |
| Catalogue sorted by a non-unique column | both page walks |
| Search term ignored | filtered page walk; search, add and change quantity |
| Adding again replaces the quantity | add twice, then remove |
| Removing a missing item answers 200 | add twice, then remove |
| Changing a quantity changes every cart with the record | two carts |
| Removing an item removes it from every cart | two carts; add twice, then remove |
| Undocumented member in the cart answer | all 8 cart tests that receive a cart |

**OpenAPI validation**
- Every request to `/api` in both classes starts with `OpenApiValidation.requestSpec()`. Only the page and health tests use the plain specification, and their paths are not in the spec.
- There is one ignore rule. It covers only `validation.request.*` messages, only when the answer is a 400 and the operation exists. Response mismatches are never ignored, and `OpenApiValidationTest` proves it for a broken 400 body.

**Other criteria**: `ProblemDetails` asserts the four members on every 400 and 404; each test creates its own carts; smoke has one happy path per area. Documentation (`docs/test-strategy.md`, `CLAUDE.md`) matches the code. No secrets, and nothing outside the owned paths.

**Worker's skill record**: present, with evidence, and covers the change type.

**Optional, not blocking**
- `GET /api/records/facets` has no end-to-end request, so its live answer is not validated against the spec here. The card does not ask for it.
- `OpenApiValidationTest` runs only at night, as the handoff says. It needs no app, so it could also run on pull requests (Task 34).

**Skills used:** code-review-and-quality, test-driven-development, source-driven-development, api-and-interface-design.
