# Task 18: Record detail endpoint

**Priority:** MEDIUM

**Issue:** #9

[tag:phase-1] [tag:backend] [tag:S]

**Description:** `GET /api/records/{id}` returns every field of a record; a missing record returns 404 in the common error format.

**Acceptance criteria:**
- [x] Detail DTO with artist, title, year, label, style, format, price, stock.
- [x] Missing id → 404 Problem Details; malformed id → 400.
- [x] `@WebMvcTest` for 200, 404 and 400.

**Verification:**
- [x] Tests pass: `./gradlew :app:test`

**Dependencies:** 17

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/java/.../controller/RecordController.java`
- `app/src/main/java/.../controller/dto/RecordDetailDto.java`
- `app/src/test/java/.../controller/RecordControllerTest.java`

**Estimated scope:** Small

---

## Handoff (round 1, backlog-worker)

**Implementation summary:** `GET /api/records/{id}` returns one record as `RecordDetailDto` (schema `RecordDetail`: id, artist, title, year, label, style, format, price as a two-decimal string, stock; all required). `CatalogueService.getRecord(long)` looks the record up with `findById` and throws `ResourceNotFoundException("Record", id)` when it is missing, which `GlobalExceptionHandler` answers with 404 Problem Details (`Record 999 was not found.`). The path variable is a `long`: `abc`, `1.5`, `42abc` and `9223372036854775808` fail conversion and Spring MVC answers 400 Problem Details whose detail names `'id'`, before the service is called. The endpoint is documented in OpenAPI (summary, int64 path id, 200/400/404).

**Files changed:**
- `app/src/main/java/io/github/carlosolles/vinylshop/controller/RecordController.java` (new handler)
- `app/src/main/java/io/github/carlosolles/vinylshop/controller/dto/RecordDetailDto.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/service/CatalogueService.java` (`getRecord`)
- `app/src/test/java/io/github/carlosolles/vinylshop/controller/RecordControllerTest.java` (`@WebMvcTest`: 200 strict JSON, price scale, 404 strict Problem Details, 400 for 4 malformed ids, 0/-1/Long.MAX_VALUE reach the service)
- `app/src/test/java/io/github/carlosolles/vinylshop/service/CatalogueServiceTest.java` (unit: found, not found with message; for PIT, Task 33)
- `app/src/test/java/io/github/carlosolles/vinylshop/service/CatalogueServiceIntegrationTest.java` (seed record 1 strict JSON through the whole stack; unknown id 404 from the real lookup)
- `app/src/test/java/io/github/carlosolles/vinylshop/controller/RecordApiDocsTest.java` (detail endpoint and `RecordDetail` schema documented)
- `app/README.md` (endpoint table row and a curl example)
- this card

**Tests and results** (Temurin 25.0.5.1, Docker Engine 29.10.2, worktree): `./gradlew build :app:test --rerun`: BUILD SUCCESSFUL; `:app:test` 116/116 passed, 0 failures, 0 errors, 0 skipped (summed from the JUnit XML; Task 17 left 101). Frontend unit tests 3/3 as part of `build`. New tests join the existing cached contexts (`@WebMvcTest` slice with the service mocked; `@SpringBootTest` classes with `@Import(PostgresTestcontainer.class)`, no `@MockitoBean`).

**Skills used:** api-and-interface-design (contract shape, 400 vs 404 split), test-driven-development (lowest layer per case), incremental-implementation.

**Decisions:**
- `RecordDetailDto` is a separate type from the list item `RecordDto` even though the members are the same today: the list and the detail are separate contracts with separate consumers (catalogue page, detail page and their Pact interactions), so either can change without moving the other. It reuses `RecordDto.PRICE_PATTERN` and `RecordDto.money` so the money rule stays in one place.
- 0 and negative ids are well-formed 64-bit integers, so they are looked up and end in 404, not 400 (docs/api-conventions.md section 3 defines "malformed" as "not the id's type"). No `@Min` on `id`.
- Task 17 review finding 2 ("consider": `violation` prefixes the object name for a class-level `ObjectError`): not applicable here. This task adds no class-level constraint and no Bean Validation at all (the 400 is a conversion error handled by Spring MVC), so the deferral stays open for the first task that adds one (cart bodies, Task 22, or the year range in Task 19 if done as a class-level constraint).

**Documentation:** `app/README.md` endpoint table and curl example. `docs/api-conventions.md` needed no change: section 3 already specifies `/api/records/abc` → 400 and unknown → 404, and section 7 the 404 shape with this exact detail.

**Remaining issues:** none. The OpenAPI baseline (Task 23) will freeze the new `RecordDetail` schema.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/32 (branch `feat/18-record-detail`; two commits, the first carries only the card move because a staging pathspec failed; the squash merge folds them).
