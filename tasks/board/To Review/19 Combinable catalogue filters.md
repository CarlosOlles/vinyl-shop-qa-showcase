# Task 19: Combinable catalogue filters

**Priority:** MEDIUM

**Issue:** #10

[tag:phase-1] [tag:backend] [tag:M]

**Description:** Filters by year range (inclusive on both bounds), label, style and format, combinable with each other and with pagination, plus a facets endpoint so the frontend can offer the values that actually exist instead of free text.

**Acceptance criteria:**
- [x] Query parameters `yearFrom`, `yearTo`, `label`, `style`, `format`; any combination works with pagination.
- [x] `yearFrom > yearTo` or unknown format → 400 Problem Details.
- [x] `GET /api/records/facets` returns the distinct labels, styles and formats (sorted) and the minimum and maximum year of the catalogue; documented in OpenAPI.
- [x] `@DataJpaTest` (Testcontainers) covers each filter, combinations, both year bounds, empty results and the facets query; `@WebMvcTest` covers the 400 cases and the facets response shape; service changes have unit tests in `CatalogueServiceTest` (Task 17).

**Verification:**
- [x] Tests pass: `./gradlew :app:test`

**Dependencies:** 17

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/java/.../repository/RecordSpecifications.java`
- `app/src/main/java/.../repository/RecordRepository.java`
- `app/src/main/java/.../controller/RecordController.java`
- `app/src/main/java/.../controller/dto/FacetsDto.java`
- `app/src/main/java/.../service/CatalogueService.java`
- `app/src/test/java/.../service/CatalogueServiceTest.java`
- `app/src/test/java/.../repository/RecordFilterTest.java`
- `app/src/test/java/.../controller/RecordControllerTest.java`

**Estimated scope:** Medium

## Handoff (round 1, backlog-worker)

**Implementation summary:** `GET /api/records` takes five optional filters, `yearFrom`, `yearTo`, `label`, `style` and `format`, combined with AND and with pagination; the totals count the matching records only. The controller builds a `RecordFilter` (domain value object: blank `label`/`style` become "not filtered", like the empty values Spring already converts to `null` for the years and the format) and passes it to `CatalogueService.listRecords(filter, page, size)`. The service rejects `yearFrom > yearTo` with `InvalidRequestException("yearFrom (1990) must not be greater than yearTo (1980).")` (400 Problem Details) before any query, then calls `RecordRepository.findMatching(filter, pageable)`, a default method over `JpaSpecificationExecutor` with `RecordSpecifications.matching(filter)` (one Criteria predicate per filter, `null` when unset, so an unset filter adds no SQL). The page-too-far-out guard now counts with `countMatching(filter)`. An unknown format (`8-track`, `lp`, `LP,EP`) or a non-integer year is a conversion error, 400 naming the parameter, from Spring MVC. `GET /api/records/facets` returns `FacetsDto` (schema `Facets`: `labels`, `styles`, `formats`, `minYear`, `maxYear`, all required, years nullable): four repository queries (`select distinct` per column and a `YearRange(min, max)` constructor query) and the service sorts labels and styles with the JDK root-locale `Collator` plus plain `String` order as tie-breaker, formats by name. Both endpoints are documented in OpenAPI (parameter schemas pinned to `integer`/`string`/the `Format` enum, so no `["integer","null"]` query parameters).

**Files changed:**
- `app/src/main/java/io/github/carlosolles/vinylshop/domain/RecordFilter.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordSpecifications.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/repository/YearRange.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordRepository.java` (`JpaSpecificationExecutor`, `findMatching`, `countMatching`, facet queries)
- `app/src/main/java/io/github/carlosolles/vinylshop/service/CatalogueService.java` (filter, year-order rule, filtered count, `facets()`, `FACET_ORDER`)
- `app/src/main/java/io/github/carlosolles/vinylshop/service/CatalogueFacets.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/controller/RecordController.java` (filter parameters, `/facets`)
- `app/src/main/java/io/github/carlosolles/vinylshop/controller/dto/FacetsDto.java` (new)
- `app/src/test/java/io/github/carlosolles/vinylshop/repository/RecordFilterTest.java` (new, `@DataJpaTest` + Testcontainers: each filter, both year bounds, a single bound each way, equal bounds, AND with a row of the test's own that OR would return, exact case-sensitive matching, empty result with zero totals, walk of every page of Jazz (23 rows), `countMatching`, distinct facet values, year span, facets following the data)
- `app/src/test/java/io/github/carlosolles/vinylshop/domain/RecordFilterRulesTest.java` (new, unit: blank to null, values kept exactly, wrong-order rule and its boundary)
- `app/src/test/java/io/github/carlosolles/vinylshop/service/CatalogueServiceTest.java` (unit: filter passed unchanged, filtered page keeps order and size, wrong order rejected before any query (also for a huge page), equal and single bounds queried, filtered count for the huge page, facet order (case, accents, tie-breaker independent of input order), empty facets; existing tests moved to `findMatching`/`countMatching`, no assertion removed)
- `app/src/test/java/io/github/carlosolles/vinylshop/controller/RecordControllerTest.java` (`@WebMvcTest`: all filters plus pagination bound, empty form values mean no filter, 6 invalid values are 400 naming the parameter without calling the service, wrong year order strict Problem Details, facets strict JSON and not routed as an id, empty-catalogue facets keep every member)
- `app/src/test/java/io/github/carlosolles/vinylshop/service/CatalogueServiceIntegrationTest.java` (whole stack: filtered request, wrong year order 400, seed facets sorted with year span 1954 to 2018)
- `app/src/test/java/io/github/carlosolles/vinylshop/controller/RecordApiDocsTest.java` (filters and facets documented)
- `app/README.md`, `docs/api-conventions.md` (section 6), this card

**Tests and results** (Temurin 25.0.5.1, Docker Engine 29.10.2, worktree): `./gradlew build :app:test --rerun`: BUILD SUCCESSFUL; `:app:test` 176/176 passed, 0 failures, 0 errors, 0 skipped (summed from the JUnit XML; Task 18 left 116). Frontend unit tests ran as part of `build`. New full-context tests reuse the cached `@SpringBootTest` + `@Import(PostgresTestcontainer.class)` context; no `@MockitoBean` repository anywhere. Mutation experiments (restored afterwards): `yearFrom` as `>` instead of `>=` fails 6 `RecordFilterTest` cases; dropping the label predicate from `matching` fails 4; removing the facet tie-breaker fails `CatalogueServiceTest.facetOrderDoesNotDependOnTheOrderTheDatabaseReturns`.

**Skills used:** api-and-interface-design (parameter and facets contract, 400 rules), test-driven-development (lowest layer per case, Java oracle for SQL), source-driven-development (Spring Data JPA 4.2 `Specification` API checked in the 4.2.0 javadoc jar: `allOf` skips `null` predicates; `JpaSpecificationExecutor.count(Specification)`).

**Decisions:**
- `yearFrom > yearTo` is checked in the service and raised as `InvalidRequestException`, not as a class-level Bean Validation constraint. So Task 17 review finding 2 (class-level `ObjectError` prefix in `GlobalExceptionHandler.violation`) still does not apply and stays deferred to the first task that adds a class-level constraint (likely cart bodies, Task 22). `GlobalExceptionHandler` is unchanged.
- `label` and `style` are exact, case-sensitive matches (values come from the facets); a value that is not one matches nothing (200, empty page). `format` is the enum, upper case only: `lp` is a 400 like `8-track` (conventions section 2: outside the set is a 400). Recorded in `docs/api-conventions.md` section 6.
- Empty values (`label=`, `format=`, `yearFrom=`) mean "no filter", because a form sends every field; the plan's v2 bug about the form dropping `yearTo` stays a frontend issue.
- Facets are sorted in Java, not with SQL `ORDER BY`, for the same collation-independence reason Task 17 gave for the catalogue order. Formats are sorted by name (`EP, LP, SINGLE`), not enum declaration order. Facets are never narrowed by the active filters.
- `RecordFilter` lives in `domain` (value object, no dependencies) so the repository can take it without depending on the service package; PIT will mutate it through `RecordFilterRulesTest` (Task 33).
- The facets' `minYear`/`maxYear` appear in the generated OpenAPI 3.1 spec as `type: ["integer", "null"]`; `RecordApiDocsTest` pins that. When Task 23 switches springdoc to OpenAPI 3.0 this becomes `nullable: true` and that assertion needs the matching update.

**Documentation:** `docs/api-conventions.md` section 6 adds the details this task decides (single bounds, empty values, exact matching, upper-case formats, the facets endpoint and its order) and section 7's example uses the real message; no existing rule changed. `app/README.md`: endpoint rows for the filters and `/facets`, two curl examples.

**Remaining issues:** none. The OpenAPI baseline (Task 23) will freeze the new parameters and the `Facets` schema.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/33 (branch `feat/19-catalogue-filters`).
