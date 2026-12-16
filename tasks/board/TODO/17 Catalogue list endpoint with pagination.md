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
- [ ] 400s from Bean Validation name the offending parameter in `detail`: override `handleHandlerMethodValidationException` and `handleMethodArgumentNotValid` in `GlobalExceptionHandler` to replace Spring's generic messages (`Validation failure`, `Invalid request content.`) with a sentence built from the first violation, per `docs/api-conventions.md` section 7 ("In the code"), with `@WebMvcTest` cases for both (owner decision, Task 15 review item 3).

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
