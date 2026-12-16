## Review (round 2, reviewer): APPROVED

**Scope:** PR #31 (`feat/17-catalogue-list`, head `e06e69d`) against `main` (`9c94be4`, an ancestor of the branch: up to date). Round 2 delta: `ApplicationSmokeTest`, `StaticFrontendTest`, `ApplicationIntegrationTest` (header) and this card; the round 1 implementation was re-read only where the delta touches it. Every file changed on the branch is inside the owned paths (the two shared-file edits are the validation-starter lines accepted in round 1).

**Round 1 findings:**
1. Required, resolved. Both classes now carry `@SpringBootTest`, `@AutoConfigureMockMvc`, `@ActiveProfiles("test")`, `@Import(PostgresTestcontainer.class)`, identical to the other `@SpringBootTest` classes; the `spring.autoconfigure.exclude` properties, the `@MockitoBean RecordRepository` fields and the per-repository rule are gone. No `@MockitoBean` remains outside `RecordControllerTest` (the `@WebMvcTest` slice, where mocking the service is intended). The "Real vs mocked" headers and the `ApplicationIntegrationTest` "Risk covered" line are accurate. No doc (`docs/`, `app/README.md`, CLAUDE.md, README.md) still describes a database-free context.
2. Consider, deferred with a note for Task 18+ in the handoff: acceptable, no class-level constraint exists yet.
3. Nit, resolved with finding 1.

**Verification run by the reviewer** (Temurin 25.0.5.1, Docker Engine 29.10.2):
- `./gradlew build :app:test --rerun`: BUILD SUCCESSFUL; `:app:test` 101/101 passed, 0 failures, 0 errors, 0 skipped (summed from the JUnit XML).
- Context sharing confirmed: the run starts exactly two Hikari pools (`HikariPool-1` for the one cached `@SpringBootTest` context, `HikariPool-2` for the `@DataJpaTest` slice), so the change removed a Spring context rather than adding one.
- Merge gated on `pr-gate` green on the final head and the branch up to date with `main` (settings, Task 14b).

**Findings:** none blocking. No new findings.

**Verdict:** APPROVED.

---

## Review (round 1, reviewer): CHANGES_REQUESTED

**Scope:** PR #31 (`feat/17-catalogue-list`, head `ddb128c`) against `main`: `CatalogueService`, `RecordController`, `RecordDto`, `PageResponse`, `GlobalExceptionHandler` overrides, the five new/changed test classes, `ApplicationSmokeTest`/`StaticFrontendTest`, `app/build.gradle.kts` + `gradle/libs.versions.toml` (validation starter only), `app/README.md`, `docs/api-conventions.md`, this card. Every changed file is inside the owned paths; the shared-file edits are the two validation-starter lines the dispatch accepted.

**Verification run by the reviewer** (Temurin 25.0.5.1, Docker Engine 29.10.2):
- `./gradlew build`: BUILD SUCCESSFUL. `./gradlew :app:test --rerun`: 101/101 passed, 0 failures, 0 skipped (summed from the JUnit XML).
- Mutation experiments (restored afterwards, worktree clean): offset guard `> Integer.MAX_VALUE` -> `>=` is killed by `CatalogueServiceTest.offsetOfExactlyIntMaxStillQueriesTheRepository`; skipping the `@RequestParam` name branch in `parameterName` is killed by `GlobalExceptionHandlerTest.constraintOnARenamedParameterNamesItAsTheClientSentIt`.
- PR checks at review time: `actionlint` and `frontend-lint` green, `build-and-smoke` still running. The branch is BEHIND `main` by `9c94be4` (docs only); update it before the next review.

**Acceptance criteria:** all met. Default 20 / cap 100 / 400 Problem Details for invalid `page`/`size` (incl. `abc`, `1.5`, `99999999999`); `@WebMvcTest` strict-JSON envelope and validation cases with the service mocked; `CatalogueServiceTest` unit tests (default, cap boundaries 100/101, order, offset boundary on both sides); integration walk proves no overlap and full coverage plus ascending id; OpenAPI summary, parameters, 200/400 and required members pinned by `RecordApiDocsTest`; both handler overrides with `@WebMvcTest` cases, including `Accept-Language: es-ES`; page past the last one and `page=2147483647` covered at all three layers. Docs (`api-conventions.md` sections 5 and 7, `app/README.md`) describe the delivered behaviour accurately. Headers follow F7. The service/web split (service returns `Page<Record>`, controller maps to DTOs) and the no-`@Validated` rule are sound.

### Findings

1. **Required: drop the database-free contexts instead of mocking a repository in them.** `ApplicationSmokeTest` and `StaticFrontendTest` now carry `@MockitoBean RecordRepository` plus a standing rule that "each new repository goes here too, in both classes". That is a per-repository tax on every later task (cart, orders...) in two classes that have nothing to do with repositories, and the mocks test nothing. The reason for excluding the datasource is gone: Task 03 excluded it "because no database exists before Task 04" (Task 03 card), and since Task 05 `:app:test` needs Docker anyway. The simpler design removes the rule and a Spring context: give both classes the same four annotations as `ApplicationIntegrationTest`, `RecordApiDocsTest` and `CatalogueServiceIntegrationTest` (`@SpringBootTest`, `@AutoConfigureMockMvc`, `@ActiveProfiles("test")`, `@Import(PostgresTestcontainer.class)`), delete the `spring.autoconfigure.exclude` properties and the mock fields, so they join the one cached context and container. Update their "Real vs mocked" headers and the `ApplicationIntegrationTest` header line that says `ApplicationSmokeTest` "excludes the datasource". (A shared test config listing every repository mock would only relocate the same tax.)

2. **Consider:** for a class-level constraint (`ObjectError`), `violation` prefixes the binding object name, which is a Java name the client never sent (`validatedItemProbe ...`, as the `range yearFrom ...` unit case shows). No endpoint has one yet, so not blocking; when Task 18+ adds a class-level constraint, prefer using the message alone for `ObjectError`.

3. **Nit:** `StaticFrontendTest` header, the reflowed "Real vs mocked" paragraph has one over-long line (goes away with finding 1).

**Next round:** address finding 1, update the branch from `main`, rerun `./gradlew :app:test --rerun` and report the counts; no other change is needed.

---

# Task 17: Catalogue list endpoint with pagination

**Priority:** HIGH

**Issue:** #8

[tag:phase-1] [tag:backend] [tag:M]

**Description:** `GET /api/records?page&size` returns the catalogue in the agreed pagination envelope. First vertical slice of the shop.

**Acceptance criteria:**
- [x] Service + controller; page size has a default and a maximum; invalid page/size → 400 Problem Details.
- [x] `@WebMvcTest` for status, serialisation and validation (service mocked).
- [x] `CatalogueServiceTest`: unit tests (JUnit 5 + Mockito, repository mocked) for the service logic (e.g. page size default and cap, mapping to DTOs). PIT mutates `service` using unit tests only (Task 33), so the service needs its own unit tests besides the integration test.
- [x] Service integration test (`@SpringBootTest` + Testcontainers) checks pages do not overlap and cover the whole catalogue.
- [x] Endpoint documented in OpenAPI (summary, parameters, responses).
- [x] 400s from Bean Validation name the offending parameter in `detail`: override `handleHandlerMethodValidationException` and `handleMethodArgumentNotValid` in `GlobalExceptionHandler` to replace Spring's generic messages (`Validation failure`, `Invalid request content.`) with a sentence built from the first violation, per `docs/api-conventions.md` section 7 ("In the code"), with `@WebMvcTest` cases for both (owner decision, Task 15 review item 3).
- [x] A page past the last one (issue #8, scenario "Page past the last one") answers 200 with `"content": []` and the totals of the whole catalogue, including page numbers whose offset does not fit an int (`page=2147483647`), tested in `RecordControllerTest`, `CatalogueServiceTest` and `CatalogueServiceIntegrationTest` (added by the orchestrator, round 1).

**Verification:**
- [x] Tests pass: `./gradlew :app:test`
- [x] Manual check: `curl 'localhost:8080/api/records?page=0&size=5'`

**Dependencies:** 15, 16

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/java/.../service/CatalogueService.java`
- `app/src/main/java/.../controller/RecordController.java`
- `app/src/main/java/.../controller/dto/RecordDto.java`
- `app/src/test/java/.../controller/RecordControllerTest.java`
- `app/src/test/java/.../service/CatalogueServiceTest.java`
- `app/src/test/java/.../service/CatalogueServiceIntegrationTest.java`

**Estimated scope:** Medium

---

## Handoff (round 1, backlog-worker)

**Branch / PR:** `feat/17-catalogue-list`, https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/31

### Implementation summary
- `GET /api/records?page&size` (`RecordController`) returns the API's own page envelope (`PageResponse<RecordDto>`: `content`, `page`, `size`, `totalElements`, `totalPages`). `page` is zero-based (default 0, `@Min(0)`); `size` is optional (`@Min(1)`), the service applies the default 20 and caps it at 100, and the envelope reports the size used.
- `CatalogueService.listRecords(page, size)`: default and cap, catalogue order `id ASC`, and a guard for pages whose offset (`page * size`) does not fit an int: Spring Data/JPA would throw (500) there, so the service answers an empty page with `repository.count()` as total.
- `RecordDto` writes the price as a decimal string with exactly two decimals (`setScale(2, HALF_EVEN).toPlainString()`), `format` as its enum name; every member is marked required in the OpenAPI schema.
- `GlobalExceptionHandler` overrides `handleHandlerMethodValidationException` and `handleMethodArgumentNotValid`: `detail` = first violation as `<name> <message>.` (`size must be greater than or equal to 1.`). The name is the `@RequestParam`/`@PathVariable` name when set, else the Java parameter name; for body fields the field name.
- Constraint messages are literal English strings: the JVM here runs in Spanish and Hibernate Validator localises its default messages to `Accept-Language`, so default keys would give non-English `detail`s (tested with `Accept-Language: es-ES`).
- OpenAPI: summary, description (order, page past the end), both parameters with type/minimum/default, 200 and 400 (`application/problem+json`) responses.

### Decisions
- **Default order = `id ASC`** (the order records were added). Ordering by artist/title would depend on the database collation (musl Alpine image vs. glibc/ICU on Neon), so the first page could differ between environments. Documented on the endpoint and in `docs/api-conventions.md` section 5.
- **No `@Validated`** on the controller: Spring MVC 7's built-in method validation handles `@Min` on parameters; `@Validated` would switch to AOP validation (`ConstraintViolationException` → 500).
- **Service returns Spring Data `Page<Record>`**, the controller maps it to DTOs (`PageResponse.from`, `RecordDto::from`), so the service does not depend on the web layer's DTOs. The mapping is covered by the strict-JSON `@WebMvcTest` cases.
- **Shared/non-owned files touched because the card requires them** (api-conventions "In the code" says Task 17 adds `spring-boot-starter-validation`): `gradle/libs.versions.toml` (new alias `spring-boot-starter-validation`, BOM-managed, no version) and `app/build.gradle.kts` (one `implementation` line with a comment). Please confirm in review.
- `ApplicationSmokeTest` and `StaticFrontendTest` (database-free contexts) failed to start once a service needed `RecordRepository`; both now declare `@MockitoBean RecordRepository` (same in both, so they still share one cached context) and their headers say so. Every future repository must be added there too.

### Files changed
- `app/src/main/java/io/github/carlosolles/vinylshop/service/CatalogueService.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/controller/RecordController.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/controller/dto/RecordDto.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/controller/dto/PageResponse.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/api/error/GlobalExceptionHandler.java`
- `app/src/test/java/io/github/carlosolles/vinylshop/service/CatalogueServiceTest.java` (new, 13 tests)
- `app/src/test/java/io/github/carlosolles/vinylshop/service/CatalogueServiceIntegrationTest.java` (new, 6 tests)
- `app/src/test/java/io/github/carlosolles/vinylshop/controller/RecordControllerTest.java` (new, 17 tests)
- `app/src/test/java/io/github/carlosolles/vinylshop/controller/RecordApiDocsTest.java` (new, 1 test)
- `app/src/test/java/io/github/carlosolles/vinylshop/api/error/GlobalExceptionHandlerTest.java` (+5 tests, probe endpoints with `@Min`/`@Max`/`@Valid`)
- `app/src/test/java/io/github/carlosolles/vinylshop/ApplicationSmokeTest.java`, `StaticFrontendTest.java` (repository mock)
- `app/build.gradle.kts`, `gradle/libs.versions.toml` (validation starter)
- `app/README.md`, `docs/api-conventions.md`, this card

### Tests and results
- `./gradlew build` (Java 25 Temurin on PATH, Docker running): BUILD SUCCESSFUL; `:app:test` 101 tests, 0 failures, 0 skipped (counted from the JUnit XML reports; 42 of them new or added in this task).
- Sanity check that the new tests catch the bug they target: with `body.setDetail(detail)` commented out, 9 tests failed (3 in `GlobalExceptionHandlerTest`, 6 in `RecordControllerTest`); restored afterwards.
- Manual check on the Compose stack (`JAR_SOURCE=prebuilt`, ports 18080/15432, project `t17`, torn down with `down -v` afterwards): `curl 'localhost:18080/api/records?page=0&size=5'` → 200, 5 records, `"size":5,"totalElements":66,"totalPages":14`, prices `"24.90"`, `"27.00"`; `size=1000` → `"size":100`; `page=50` → `{"content":[],"page":50,"size":20,"totalElements":66,"totalPages":4}`; `size=0` with `Accept-Language: es` → 400 `application/problem+json`, `"detail":"size must be greater than or equal to 1."`; `page=abc` → 400 naming `'page'`; `page=2147483647&size=100` → empty 200 with totals. `/v3/api-docs` documents the endpoint.
- API smoke suite (`:api-tests:apiSmokeTest`) not run locally: unchanged module, runs in CI.

### Skills used
None invoked explicitly; followed CLAUDE.md, CONSTRAINTS.md (F1–F9) and docs/api-conventions.md.

### Documentation changes
- `docs/api-conventions.md`: section 5 states the default order (`id ASC`, collation-independent) and the huge-page case; section 7 "In the code" now describes the delivered overrides, the literal-English-message rule and the no-`@Validated` rule.
- `app/README.md`: endpoint row and a `curl` example.
- CLAUDE.md: no new build/test command, so not touched.

### Remaining issues / notes for later tasks
- springdoc's schema for the 400 body is Spring's `ProblemDetail` class, which lists `type` and a `properties` map that the API never sends. Task 23 (OpenAPI baseline) may want a dedicated Problem schema.
- The OpenAPI spec is still 3.1 (`springdoc.api-docs.version=openapi_3_0` is Task 23's job).

---

## Handoff (round 2, backlog-worker)

**Branch / PR:** `feat/17-catalogue-list`, https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/31 (same PR)

### Review findings addressed
1. **Required, done.** `ApplicationSmokeTest` and `StaticFrontendTest` now carry the same four annotations as `ApplicationIntegrationTest`, `RecordApiDocsTest` and `CatalogueServiceIntegrationTest` (`@SpringBootTest`, `@AutoConfigureMockMvc`, `@ActiveProfiles("test")`, `@Import(PostgresTestcontainer.class)`). The `spring.autoconfigure.exclude` properties, the `@MockitoBean RecordRepository` fields and the "each new repository goes here too" rule are gone. All five `@SpringBootTest` classes now share one cached context and container (the test log shows two Hikari pools: that one plus the `@DataJpaTest` slice of `RecordRepositoryTest`/`CatalogueSeedDataTest`). The "Real vs mocked" headers of both classes now say nothing is mocked, and the `ApplicationIntegrationTest` "Risk covered" line no longer says `ApplicationSmokeTest` excludes the datasource. The round 1 decision bullet about the repository mocks is superseded by this change.
2. **Consider, not changed:** no endpoint has a class-level constraint yet. Note for Task 18+: for an `ObjectError`, use the message alone in `detail`, without the binding object name.
3. **Nit, resolved** by finding 1: the over-long header line was rewritten.

### Branch update
Merged `origin/main` (`9c94be4`, docs only) into the branch with a merge commit, no rebase and no force-push.

### Files changed (round 2)
- `app/src/test/java/io/github/carlosolles/vinylshop/ApplicationSmokeTest.java`
- `app/src/test/java/io/github/carlosolles/vinylshop/StaticFrontendTest.java`
- `app/src/test/java/io/github/carlosolles/vinylshop/ApplicationIntegrationTest.java` (header only)
- this card

### Tests and results
- `./gradlew build :app:test --rerun` (Temurin 25.0.5.1 on PATH, Docker Engine 29.10.2): no failures. `:app:test`: 101 tests, 0 failures, 0 errors, 0 skipped (summed from the JUnit XML reports). The count is unchanged because no test was added or removed. The same tests now run against the real context.

### Documentation changes
None beyond the test headers. No doc described the excluded-datasource setup (checked `app/README.md`, `docs/`, CLAUDE.md). CLAUDE.md already says `:app:test` needs a running Docker engine.

### Skills used
None invoked explicitly.
