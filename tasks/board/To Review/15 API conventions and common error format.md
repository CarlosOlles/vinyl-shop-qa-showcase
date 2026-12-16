# Task 15: API conventions and common error format

**Priority:** HIGH

[tag:phase-1] [tag:api] [tag:M]

**Description:** Fix the API's shared rules before any endpoint exists, because Pact contracts and OpenAPI checks will freeze them: error format, pagination envelope, money representation and naming.

**Acceptance criteria:**
- [x] `docs/api-conventions.md`: errors as RFC 9457 Problem Details, pagination envelope (`content`, `page`, `size`, `totalElements`, `totalPages`; `page` is zero-based, as in Spring Data), prices and totals as decimal strings, identifiers (numeric for records, UUID for carts), camelCase JSON, `/api` prefix.
- [x] Global exception handler produces the common error format for 400, 404 and 500 (500 never leaks stack traces or internal messages).
- [x] `@WebMvcTest` covers each error status and its body shape.

**Verification:**
- [x] Tests pass: `./gradlew :app:test`
- [ ] Manual check: conventions doc reviewed by the owner (it is hard to change later).

**Dependencies:** 05, C2

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/api-conventions.md`
- `app/src/main/java/.../api/error/GlobalExceptionHandler.java`
- `app/src/test/java/.../api/error/GlobalExceptionHandlerTest.java`

**Estimated scope:** Medium

---

## Handoff (round 1, worker)

**Implementation summary.** Added the API's common error format and wrote the conventions down.
- `GlobalExceptionHandler` (`@RestControllerAdvice`, extends Spring MVC's `ResponseEntityExceptionHandler`): Spring's own exceptions (type mismatch, missing parameter, unreadable body, unknown path, wrong method, validation...) already become Problem Details with the right 4xx; the class adds `ResourceNotFoundException` → 404, `InvalidRequestException` → 400, a catch-all `Exception` → 500 (logged with the full stack trace server-side), and overrides `createResponseEntity` so every body gets `instance` = request path (no query string; Spring 7.1 no longer fills it in) and every 5xx gets one fixed `detail`, whichever handler built it (covers `ErrorResponseException`/`ResponseStatusException` with a 5xx and Spring's own 500s).
- `ResourceNotFoundException(resource, id)` and `InvalidRequestException(detail)`: plain `RuntimeException`s with no HTTP types, so services can throw them without depending on Spring MVC.
- `docs/api-conventions.md`: paths and versioning (`/api`, no version), JSON (camelCase, members always present, `null` not omitted, arrays never null), identifiers (record int64 number, cart random UUID string; malformed → 400, unknown → 404), money (decimal string, exactly two decimals, `^\d+\.\d{2}$`, `BigDecimal`, HALF_EVEN), pagination (zero-based `page`, `size` default 20, max 100, capped; envelope `content`/`page`/`size`/`totalElements`/`totalPages`; page past the end and no match = 200 empty; stable order with `id` tie-breaker; own DTO, not Spring Data `Page`), query parameters and filters, Problem Details (members, status code table, what is contract and what is not), methods and success codes (201 + `Location` for cart creation, cart operations return the whole cart), and the one known limit.
- ADR 0008 records the three expensive-to-change choices and their alternatives; indexed in `docs/adr/README.md`; linked from the handler Javadoc and the conventions doc.

**Files changed.**
- `app/src/main/java/io/github/carlosolles/vinylshop/api/error/GlobalExceptionHandler.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/api/error/ResourceNotFoundException.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/api/error/InvalidRequestException.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/api/error/package-info.java` (new)
- `app/src/test/java/io/github/carlosolles/vinylshop/api/error/GlobalExceptionHandlerTest.java` (new)
- `docs/api-conventions.md` (new), `docs/adr/0008-api-conventions.md` (new), `docs/adr/README.md` (index row)
- this card

**Tests and results** (local, JDK 25.0.5.1, Docker engine running):
- `./gradlew :app:test --tests '*GlobalExceptionHandlerTest'`: 11/11 passed.
- `./gradlew :app:test --rerun`: 27/27 passed, 0 skipped (ApplicationConfigTest 2, ApplicationIntegrationTest 4, ApplicationSmokeTest 4, StaticFrontendTest 5, GlobalExceptionHandlerTest 11, PostgresImageInSyncTest 1).
- `./gradlew build`: BUILD SUCCESSFUL (frontend tests and build, api-tests compile).
- Mutation check by hand: removing the 5xx `setDetail` line makes `serverErrorBuiltBySpringItselfAlsoHidesItsDetail` fail (1/11); restored.

**What the test covers.** 404 (strict JSON equality), 400 from `InvalidRequestException` (strict), malformed path id and non-numeric query parameter (detail names the parameter), missing required parameter, unreadable JSON body (no parser message), unknown `/api` path → 404, wrong method → 405 with `Allow`, unexpected exception → 500 (strict; no secret, no class names), Spring-built 5xx with an internal detail → hidden, and successful responses left untouched. Every error asserts `application/problem+json` and exactly the keys `title`, `status`, `detail`, `instance`. A nested test-only `ProbeController` stands in for real endpoints; Spring Boot's `TestTypeExcludeFilter` keeps nested classes of test classes out of component scanning, so it never reaches other contexts or the OpenAPI spec.

**Skills used.** None invoked through the Skill tool. Their practices were applied by hand: source-checked APIs (looked up `ResponseEntityExceptionHandler`, `HttpEntityMethodProcessor`, `AbstractJsonContentAssert` in the Spring 7.1.0 sources in the Gradle cache), a red-first run (10/11 failed on `type`, then adjusted), and an ADR for the decision (ADR 0008).

**Decisions.**
- `type` is **omitted** (RFC 9457 §3.1.1: absent = `about:blank`). Spring Framework 7's Jackson mixin drops it when it is `about:blank`; writing it out would need a custom serialiser for no gain. Custom problem types can be added later as a non-breaking change. Flagged for the owner's review of the doc.
- Every 5xx (not only 500) gets the fixed detail.
- `instance` is the path without the query string.
- The wording of `detail` is explicitly **not** part of the contract (Pact/API tests match it by type), so messages can improve later.
- Unknown non-API paths (e.g. `/missing.html`) also get a 404 Problem Details instead of Boot's whitelabel page; consistent, and no page links to missing files.
- No `spring-boot-starter-validation` added: `app/build.gradle.kts` and the catalog are owned by Task 16 this round, and nothing here needs it. The doc says Task 17 adds it; its 400s go through the same handler.

**PR.** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/28 (branch `feat/15-api-conventions`).

**Documentation changes.** `docs/api-conventions.md`, ADR 0008 and the ADR index. CLAUDE.md is not changed because no command changed. `app/README.md` is not owned; it could link the conventions later.

**Remaining issues.**
- Verification "conventions doc reviewed by the owner" is still open (manual, owner only). Points worth the owner's attention: omitted `type`, members always present with `null`, `201` + `Location` for cart creation and `200` + whole cart for item operations, unknown query parameters ignored.
- Errors raised before Spring MVC (filters, container-rejected requests) still use Boot's `/error` format; documented as a limit (no filters in v1).
