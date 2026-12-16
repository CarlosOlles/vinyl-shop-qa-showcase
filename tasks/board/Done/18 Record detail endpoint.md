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

---

## Review (round 1, reviewer): APPROVED

**Scope checked:** PR #32 diff against `main` (head `da97c9f`, up to date with `main`): `RecordController`, `RecordDetailDto`, `CatalogueService.getRecord`, the four test classes, `app/README.md`, this card. No file outside the owned paths changed.

**Acceptance criteria:**
- Detail DTO with artist, title, year, label, style, format, price, stock: met (`RecordDetailDto`, plus `id`; all members required in the OpenAPI schema; price a two-decimal string via the shared `RecordDto.money`).
- Missing id → 404 Problem Details; malformed id → 400: met. 404 is strict Problem Details with `Record 999 was not found.`; `abc`, `1.5`, `42abc` and `9223372036854775808` are 400 Problem Details naming `'id'` and never reach the service.
- `@WebMvcTest` for 200, 404 and 400: met in `RecordControllerTest`, with a full-stack seed-row test and an unknown-id 404 against PostgreSQL in `CatalogueServiceIntegrationTest`.

**Worker decisions judged:**
- Separate `RecordDetailDto`: accepted. Two contracts with two consumers (catalogue and detail pages, separate Pact interactions) justify two types; the money rule and price pattern are reused from `RecordDto`, so there is no duplicated logic, only a duplicated member list.
- 0 and negative ids → 404, not 400: accepted. `docs/api-conventions.md` section 3 defines the record id as a 64-bit integer with "malformed" = `/api/records/abc` → 400, and section 7 lists 400 for values that "cannot be converted" or are "outside its allowed range"; no range is defined for ids, so any `long` is well formed and an id no record has is unknown → 404. Pinned by `anyLongIsAWellFormedId` and documented in the OpenAPI description and the README.

**Verification (reviewer, own run):** Temurin 25.0.5.1, Docker Engine 29.10.2, in the worktree: `./gradlew build --rerun-tasks`: BUILD SUCCESSFUL; `:app:test` 116/116 passed, 0 failures, 0 errors, 0 skipped (summed from the JUnit XML); frontend unit tests and Vite build ran as part of `build`.

**Mutation experiment:** replaced `RecordDto.money(record.getPrice())` with `record.getPrice().toPlainString()` in `RecordDetailDto`; `RecordControllerTest` failed (`recordDetailPriceWithoutTwoDecimalsIsWrittenWithTwo`). File restored from a copy; working tree clean afterwards.

**Five axes:** correctness as above; readable, every test class header updated (layer, risk, why, real vs mocked) and edge-case comments present; architecture follows Task 17's controller/service/DTO split and the existing `ResourceNotFoundException` → `GlobalExceptionHandler` path; security: the id is bound as a `long` and looked up through Spring Data `findById` (parameterised), the 400 detail exposes only the parameter name; performance: one primary-key lookup.

**Documentation:** `app/README.md` endpoint row and curl example are accurate. `docs/api-conventions.md` needs no change (sections 3 and 7 already describe this endpoint's 400/404 split and the 404 shape); verified.

**Findings:**
- Nit: the handoff mentions the first commit carries only the card move; the squash merge folds it, no action.
- FYI: the Task 17 deferred "consider" on class-level `ObjectError` naming stays open, correctly, since this task adds no Bean Validation.

**Verdict:** APPROVED.
