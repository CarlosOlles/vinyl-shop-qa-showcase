# Task 17: Catalogue list endpoint with pagination

**Priority:** HIGH

**Issue:** #8

[tag:phase-1] [tag:backend] [tag:M]

**Description:** `GET /api/records?page&size` returns the catalogue in the agreed pagination envelope. First vertical slice of the shop.

**Acceptance criteria:**
- [ ] Service + controller; page size has a default and a maximum; invalid page/size → 400 Problem Details.
- [ ] `@WebMvcTest` for status, serialisation and validation (service mocked).
- [ ] `CatalogueServiceTest`: unit tests (JUnit 5 + Mockito, repository mocked) for the service logic (e.g. page size default and cap, mapping to DTOs). PIT mutates `service` using unit tests only (Task 33), so the service needs its own unit tests besides the integration test.
- [ ] Service integration test (`@SpringBootTest` + Testcontainers) checks pages do not overlap and cover the whole catalogue.
- [ ] Endpoint documented in OpenAPI (summary, parameters, responses).

**Verification:**
- [ ] Tests pass: `./gradlew :app:test`
- [ ] Manual check: `curl 'localhost:8080/api/records?page=0&size=5'`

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
