# Task 19: Combinable catalogue filters

**Priority:** MEDIUM

**Issue:** #10

[tag:phase-1] [tag:backend] [tag:M]

**Description:** Filters by year range (inclusive on both bounds), label, style and format, combinable with each other and with pagination, plus a facets endpoint so the frontend can offer the values that actually exist instead of free text.

**Acceptance criteria:**
- [ ] Query parameters `yearFrom`, `yearTo`, `label`, `style`, `format`; any combination works with pagination.
- [ ] `yearFrom > yearTo` or unknown format → 400 Problem Details.
- [ ] `GET /api/records/facets` returns the distinct labels, styles and formats (sorted) and the minimum and maximum year of the catalogue; documented in OpenAPI.
- [ ] `@DataJpaTest` (Testcontainers) covers each filter, combinations, both year bounds, empty results and the facets query; `@WebMvcTest` covers the 400 cases and the facets response shape; service changes have unit tests in `CatalogueServiceTest` (Task 17).

**Verification:**
- [ ] Tests pass: `./gradlew :app:test`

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
