# Task 20: Accent- and case-insensitive search

**Priority:** MEDIUM

**Issue:** #11

[tag:phase-1] [tag:backend] [tag:M]

**Description:** Free-text search over title and artist that ignores case and accents, combinable with filters. Uses PostgreSQL `unaccent` (enabled in `V1__baseline.sql`, Task 04), which is why integration tests need a real Postgres (ADR 0001).

**Acceptance criteria:**
- [x] `q` parameter searches title and artist; `unaccent` and case folding are applied to both the column and the term.
- [x] Search-term normaliser (trim, collapse spaces, escape `%`/`_` so they match literally) with unit tests.
- [x] An empty or blank `q` returns the whole catalogue, still combinable with filters and pagination (D9).
- [x] Integration tests: `camaron` = `Camarón`, upper case, extra spaces, `AC/DC`, `'`, `%`, no results, empty and blank query.

**Verification:**
- [x] Tests pass: `./gradlew :app:test`

**Dependencies:** 19

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/java/.../domain/SearchTermNormaliser.java`
- `app/src/main/java/.../repository/RecordSpecifications.java`
- `app/src/test/java/.../domain/SearchTermNormaliserTest.java`
- `app/src/test/java/.../repository/RecordSearchTest.java`

**Estimated scope:** Medium

## Handoff (round 1, backlog-worker)

**Implementation summary:** `GET /api/records` takes an optional free-text `q`. The controller passes it as the new first component of `RecordFilter` (`searchTerm`), whose compact constructor normalises it with the new `domain/SearchTermNormaliser.normalise` (Unicode-aware trim, inner whitespace runs collapsed to one space, empty or blank to `null` = no search, D9). `RecordSpecifications.search(term)` adds `lower(unaccent(artist)) LIKE lower(unaccent(?)) ESCAPE '\' OR lower(unaccent(title)) LIKE lower(unaccent(?)) ESCAPE '\'` to the other filters with AND (`Specification.allOf`, `null` when no term). The pattern comes from `SearchTermNormaliser.containsPattern` (`%term%` with `\`, `%` and `_` escaped). Case and accents are folded only in SQL, on both sides, so the column and the term go through the same function. Service and repository signatures are unchanged: the term travels inside `RecordFilter`.

**Files changed:**
- `app/src/main/java/io/github/carlosolles/vinylshop/domain/SearchTermNormaliser.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/domain/RecordFilter.java` (`searchTerm` component, normalised)
- `app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordSpecifications.java` (`search` specification)
- `app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordRepository.java` (Javadoc only)
- `app/src/main/java/io/github/carlosolles/vinylshop/controller/RecordController.java` (`q` parameter with OpenAPI description and example; operation text; `example = "LP"` on `format`, the Task 19 ledger nit)
- `app/src/test/java/io/github/carlosolles/vinylshop/domain/SearchTermNormaliserTest.java` (new, unit, 26 cases: trim, collapse, tabs/newlines/NBSP, null/empty/blank, escaping of `%`, `_`, `\`)
- `app/src/test/java/io/github/carlosolles/vinylshop/repository/RecordSearchTest.java` (new, `@DataJpaTest` + Testcontainers, 31 cases: title only, artist only, substring, either column without duplicates, `camaron`/`CAMARÓN`/`Camarón`/`CAMARON`, `pena`/`PEÑA`, `lucia`, `rosalia`, accent only on the term (`nírvána`), accents on titles (`koln concert`, `TRAICION`), extra spaces, `AC/DC`, `'`, `%`, `100%`, `_` and `\` with rows of the test's own, no results with zero totals, empty and blank terms, blank term plus filter, search + year filter + pagination; a Java `Normalizer` oracle independent of the SQL)
- `app/src/test/java/io/github/carlosolles/vinylshop/domain/RecordFilterRulesTest.java` (blank `q` is no search, term kept normalised)
- `app/src/test/java/io/github/carlosolles/vinylshop/controller/RecordControllerTest.java` (`q` reaches the service normalised together with every filter and the pagination; `q=` means no search)
- `app/src/test/java/io/github/carlosolles/vinylshop/controller/RecordApiDocsTest.java` (`q` documented as an optional string)
- `RecordFilterTest`, `CatalogueServiceTest`: constructor calls get `null` as the new first argument (mechanical, no assertion changed)
- `app/README.md`, `docs/api-conventions.md` (section 6), this card

**Tests and results** (Temurin 25.0.5.1 on PATH, Docker Engine 29.10.2, main folder): `./gradlew :app:test`: 234/234 passed, 0 failures, 0 errors, 0 skipped (summed from the JUnit XML). `./gradlew build`: BUILD SUCCESSFUL. Runtime: `docker compose up --build -d --wait`, then `curl` checks (`q=camaron` finds both Camarón records, `q=%25` only `100% Colombian`, `q=%20%20` the whole catalogue, `q=AC%2FDC&yearFrom=1979&size=1` totals 2 over 2 pages, `q=zzz` an empty page with 0 totals, `/v3/api-docs` lists `q`) and `./gradlew :api-tests:apiSmokeTest`: 5/5 passed; stack stopped with `docker compose down`. Generated SQL checked with `SPRING_JPA_SHOW_SQL=true`: the pattern is a bound `?`.
Mutation experiments (restored, re-run green afterwards): `unaccent` removed from the term side fails 4 `RecordSearchTest` cases; `_` no longer escaped fails 1 `RecordSearchTest` and 2 `SearchTermNormaliserTest` cases.

**Skills used:** using-agent-skills, api-and-interface-design (`q` contract, D9), test-driven-development (lowest layer per case, SQL-independent oracle, mutation checks), source-driven-development (Hibernate 7.4.15 sources: `SqmCriteriaNodeBuilder.value` binds a parameter, `cb.literal` is inlined).

**Decisions:**
- **Bound parameter via `HibernateCriteriaBuilder.value`.** A first version used JPA `cb.literal(pattern)`; the SQL log showed Hibernate inlines it as a string literal (escaped, but user text in the statement). Standard JPA cannot pass a plain value as a function argument, so the specification casts the builder to `HibernateCriteriaBuilder` (Hibernate is the only JPA provider here) and uses `value(...)`, which renders `?`. Commented in `RecordSpecifications.search`.
- `searchTerm` is the first component of `RecordFilter` (search, then filters), not a separate service parameter, so the service, repository and the page-too-far guard needed no change.
- Case and accent folding stay in PostgreSQL on both sides (card criterion; plan section 6, v2 bug); Java only trims, collapses and escapes. Whitespace handling is Unicode-aware (NBSP counts as a space).
- Phrase match: the whole normalised term must appear in the artist or in the title (`miles davis` does not match a record whose artist is "Davis, Miles"). Issue #11 asks for nothing more; word-by-word AND would be a later change.
- No maximum length for `q`: it is bound and only used in `LIKE` over 66 rows; not in the card or issue. No class-level constraint added, so the Task 17 `ObjectError` finding still does not apply.
- No index: `lower(unaccent(...))` cannot use one (`unaccent` is not `IMMUTABLE`), which is fine for the catalogue size; noted for v2 if the catalogue grows.

**Documentation:** `docs/api-conventions.md` section 6: a rule for `q` (artist or title, case and accents ignored, whitespace, every character literal, AND with filters). `app/README.md`: endpoint row and a `curl` example. No new command, so `CLAUDE.md` unchanged.

**Remaining issues:** none. The OpenAPI baseline (Task 23), the frontend search box (Task 26) and API E2E (Task 30) build on `q`. Note for the reviewer: Docker Desktop was not running at the start; the worker started it to run the Testcontainers tests and left it running.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/36 (branch `feat/20-accent-insensitive-search`, body `Closes #11` as PR #33 did for #10). The branch has three commits: the first (`3429bcb`) holds only the card move, because the staging command failed on the old card path and the commit went ahead; the next ones hold the change and this note. No force-push; the squash merge combines them.
