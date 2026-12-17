# Checkpoint C3: Catalogue API (after Tasks 15–20)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-1] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms the catalogue API and its conventions before the cart and the frontend build on them. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Tasks 21 and 24 depend on it.

**Acceptance criteria:**
- [ ] `./gradlew build` passes.
- [ ] List, detail, facets, filters and search (including an empty search returning everything) work through `curl` against the Compose stack.
- [ ] API conventions reviewed with the owner.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C2, 15, 16, 17, 18, 19, 20

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS

---

## Handoff (worker, round 1, 2026-12-17)

**Status:** evidence collected; waiting for the owner's sign-off and conventions review (`NEEDS-OWNER` below). Not signed off by the worker.

All evidence below was produced in this run on branch `chore/C3-catalogue-api` at `17b9e00` (origin/main), Windows 11, Temurin 25.0.5.1, Docker engine 29.10.2.

### 1. `./gradlew build` passes

`./gradlew build --rerun-tasks` (nothing reused from earlier runs): **BUILD SUCCESSFUL in 1m 13s**, 12 tasks executed.

- `:app:test`: 234 tests in 16 classes, 0 failures, 0 errors, 0 skipped (from `app/build/test-results/test/*.xml`). Includes `RecordControllerTest` 38, `RecordSearchTest` 31, `CatalogueServiceTest` 28, `SearchTermNormaliserTest` 26, `RecordRepositoryTest` 22, `RecordFilterTest` 18, `GlobalExceptionHandlerTest` 16, `RecordFilterRulesTest` 14, `CatalogueServiceIntegrationTest` 11, `CatalogueSeedDataTest` 10, `RecordApiDocsTest` 4 (Testcontainers PostgreSQL for the database-backed classes).
- Frontend (through Gradle): `:app:frontendTest` 3/3 passed, Vite build of the three pages OK.

### 2. Catalogue API through `curl` against the Compose stack

Stack: `docker compose down -v` (fresh database), then `JAR_SOURCE=prebuilt docker compose up --build -d --wait` with the jar from step 1. Both containers healthy (`postgres:18.7-alpine`, `vinyl-shop-app:local`); `/actuator/health` 200 `{"status":"UP"}`. Seed: 66 records.

| Check | Request | Result |
|---|---|---|
| List, defaults | `GET /api/records` | 200 `application/json`; `page 0, size 20, totalElements 66, totalPages 4`, ordered by id (1 Kind of Blue, 2 Bags' Groove...) |
| List, explicit page | `?page=0&size=3` | 200; 3 items, `totalPages 22`; price `"24.90"` (two-decimal string), stock integer |
| Size cap | `?size=1000` | 200; `"size":100`, `totalPages 1` |
| Page past the end | `?page=999`, `?page=2147483647` | 200; `content []`, totals 66/4 |
| Invalid pagination | `?page=-1`, `?size=0`, `?page=abc`, `?page=2147483648` | 400 `application/problem+json`; `page must be greater than or equal to 0.`, `size must be greater than or equal to 1.`, `Failed to convert 'page' with value: ...` |
| Detail | `GET /api/records/1` | 200; all fields: id, artist, title, year, label, style, format, price, stock |
| Detail, unknown | `/api/records/999999`, `/api/records/0` | 404 Problem Details, `Record 999999 was not found.`, `instance` = path |
| Detail, malformed | `/api/records/abc`, `/api/records/1.5` | 400 Problem Details naming `id` |
| Facets | `GET /api/records/facets` | 200; 35 labels and 7 styles, alphabetical for a person (`Capitol`, `CBS`; `El Europeo Música`, `EMI`), `formats ["EP","LP","SINGLE"]`, `minYear 1954`, `maxYear 2018` |
| Filters combined | `?style=Jazz&yearFrom=1970&yearTo=1980` | 200; 5 records, all Jazz 1970–1980 inclusive (Bitches Brew 1970 ... American Garage 1979) |
| Exact label/style | `?label=Columbia&style=Jazz` / `?label=columbia` | 7 / 0 (case-sensitive, empty page not an error) |
| Format | `?format=EP` / `?format=lp` | 2 EPs / 400 naming `format` |
| Year rule | `?yearFrom=1990&yearTo=1980`, `?yearFrom=x` | 400; `yearFrom (1990) must not be greater than yearTo (1980).` / conversion error naming `yearFrom` |
| Empty filter values | `?label=&format=&yearFrom=` | 200; whole catalogue (66) |
| Search, accents and case | `?q=camaron`, `?q=CAMARÓN`, `?q=koln` | 200; both Camarón de la Isla records / both again / The Köln Concert |
| Search, literal wildcard | `?q=%25` (`%`) | 200; only `100% Colombian` |
| **Empty search returns everything** | `?q=&size=1`, `?q=%20%20%20&size=1` (blank) | 200; `totalElements 66` both (D9) |
| Search, no match | `?q=zzzznotfound` | 200; `content []`, `totalElements 0`, `totalPages 0` |
| Search + filter + paging | `?q=the&format=LP&size=2` | 200; 19 matches, `totalPages 10` |
| Wrong method | `POST /api/records` | 405, `Allow: GET`, Problem Details |
| Unknown API path | `GET /api/nope` | 404 Problem Details |
| OpenAPI | `/v3/api-docs`, `/swagger-ui.html` | paths `/api/records`, `/api/records/facets`, `/api/records/{id}`; `format` enum `LP, EP, SINGLE`; price pattern `^\d+\.\d{2}$`; Problem Details documented; Swagger UI 302 to `/swagger-ui/index.html` |

Also run against the same stack: `./gradlew :api-tests:apiRegressionTest` passed (5/5: `HealthSmokeTest` 1, `FrontendPagesSmokeTest` 4). The module has no catalogue tests yet; that is Task 30 (planned), not a gap of this checkpoint. Stack stopped afterwards with `docker compose down` (volume kept).

### 3. API conventions: review notes for the owner

Checked the live behaviour against [`docs/api-conventions.md`](../../../docs/api-conventions.md) (approved 2026-12-16). Everything in the table above matches sections 1–8: `/api` prefix, plural nouns, camelCase, page envelope, zero-based pages with default 20 and cap 100, money as two-decimal strings, Problem Details with `title`/`status`/`detail`/`instance` and no extra members, 400/404/405 as specified. No deviation that breaks the documented contract.

Minor observations (wording of `detail`, which section 7 says is **not** part of the contract):

1. Spring-generated `detail` sentences have no full stop (`Failed to convert 'page' with value: 'abc'`), while the app's own ones do (`Record 0 was not found.`). Section 7 already quotes the Spring form as an example, so it is documented, just inconsistent.
2. An unknown `/api/...` path answers `No static resource api/nope.`: it mentions "static resource", an implementation detail, for an API path. Harmless (status and shape are right).

Neither blocks Tasks 21 or 24. Possible follow-up, only if the owner wants it: an XS task "Uniform wording for Spring-generated Problem Details (`detail` ends with a full stop; API 404 says the path does not exist)", touching `GlobalExceptionHandler` and its test.

### Owner question (NEEDS-OWNER)

1. **Sign-off:** do you sign off C3 (catalogue API: build, list, detail, facets, filters and search verified above)? Please give name and date for the card.
2. **Conventions review:** do you confirm the API conventions as implemented, unchanged?
3. **Follow-ups:** should observations 1–2 become a new XS task (recommended: no, or low priority, since `detail` wording is outside the contract and Tasks 23/28 match it by type), or be dropped?

Recommendation: sign off with no follow-up tasks, or with the XS wording task at LOW priority.

### Skills used

- api-and-interface-design: reviewed the live endpoints against the conventions (consistent error format, pagination envelope, naming, validation at the boundary) for section 3.
- git-workflow-and-versioning: branch `chore/C3-catalogue-api`, one card-only commit with a conventional subject, PR against `main`.

PR: https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/38 (do not merge before the owner answers).

Files changed: this card only (moved TODO → In Progress → To Review). Documentation: none needed (a checkpoint changes no behaviour).

## Owner answer (2026-12-17)

Question: the three-part owner question above (sign-off, conventions review, follow-ups for the two Problem Details wording points).

Answer, from the owner Carlos Ollés in chat on 2026-12-17: "Sign off, no follow-up".

1. **Sign-off:** C3 signed off by the owner, Carlos Ollés, on 2026-12-17.
2. **Conventions review:** the API conventions are confirmed as built, unchanged.
3. **Follow-ups:** none. The two wording observations do not become a task.
