> **BLOCKED (2026-12-22):** the suite is written, but `apiRegressionTest` is red (16 of 39) because of a defect in the published API spec, outside this task's paths. See "Blocker" in the handoff below. Do not add an ignore rule to get green.

# Task 30: API E2E suite with REST Assured

**Priority:** MEDIUM

[tag:phase-1] [tag:api-tests] [tag:M]

**Description:** End-to-end API tests against the running app: full flows and error codes, every response validated against `docs/openapi.yaml`, tagged `smoke` or `regression`.

**Acceptance criteria:**
- [ ] Flows: search → add to cart → change quantity → total; filters + pagination; error codes (400/404).
- [ ] Three more flows, asked for by the owner on 2026-12-22:
  - Search, filters and pagination together: walking every page repeats no record and misses none.
  - The rest of the cart's life: adding the same record twice gives one line with the summed quantity; removing it leaves an empty cart; removing it again is a 404.
  - Two carts at once: changing one never changes the other.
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

---

## Handoff (round 1, 2026-12-22): BLOCKED, committed locally, not pushed, no PR

**Blocker: `docs/openapi.yaml` describes `ProblemDetail.instance` wrongly**
- The spec says `format: uri`, which is an absolute URI. The API answers with a path (`"/api/records/abc"`), which is what `docs/api-conventions.md` section 7 documents and RFC 9457 allows. The API is right and the spec is wrong.
- Effect: a client that validates against the spec rejects every documented 400 and 404. All 16 failures report the same single error, `validation.response.body.schema.format.uri` on `/instance`.
- Proposed fix, a separate task in `app/**`: make the generated schema say `format: uri-reference` for `instance` (springdoc derives `uri` from the Java type `URI`; the `Location` header already says `uri-reference`), then `./gradlew updateOpenApiBaseline`. `type` has the same format, but the API never sends it. It changes the published contract, so it needs its own PR and the owner's approval.
- Checked: with that one word changed in a copy of the spec (build output only), the same suite against the same app passes 39 of 39.
- After the fix lands: update this branch from `main`, run both tasks, tick the last boxes, push, open the PR.

**Implementation**
- `support/OpenApiValidation`: request spec with the Atlassian filter, against the committed baseline (copied to the test classpath by Gradle). Request errors are ignored only when the API answered 400.
- `support/ProblemDetails`: explicit check of status, content type, `title`, `status`, `detail`, `instance`.
- `CatalogueApiTest`, `CartApiTest`: the flows on the card, including the owner's three, and representative 400/404 cases.
- `OpenApiValidationTest`: canned answers that break the spec must be rejected.

**Files:** `api-tests/build.gradle.kts`, the five Java files above, `gradle/libs.versions.toml` (comment), `CLAUDE.md` (API tests), `docs/test-strategy.md` (new section "API end-to-end tests").

**Acceptance criteria**
- Written and passing: search, cart and total flow; filters and pagination; walking every page; two carts; validation on every `/api` request; own data per test; tags.
- Written and red because of the blocker: every 400/404 case, and the flow that adds twice and removes twice (its last step is a 404).

**Tests** (own stack `vinyl-shop-30`, port 8130)
- `apiSmokeTest`: 8 of 8 passed.
- `apiRegressionTest`: 23 of 39 passed, 16 failed (blocker), 0 skipped.
- `./gradlew build -x :app:test -x :app:frontendTest`: successful. The app's own tests were not run: nothing in `app/` changed.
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

**Remaining issues:** the blocker. Test carts stay in the database, because v1 has no endpoint to delete one.
