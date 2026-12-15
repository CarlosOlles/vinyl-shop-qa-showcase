# Task 22: Cart API endpoints

**Priority:** HIGH

**Issue:** #12

[tag:phase-1] [tag:backend] [tag:M]

**Description:** REST endpoints for the cart: create, read, add item, change quantity, remove item, all returning the cart with its total.

**Acceptance criteria:**
- [ ] `POST /api/carts`, `GET /api/carts/{id}`, `POST /api/carts/{id}/items`, `PUT /api/carts/{id}/items/{recordId}`, `DELETE /api/carts/{id}/items/{recordId}`.
- [ ] Unknown cart or record → 404; malformed cart id (not a UUID) or quantity < 1 → 400; all in Problem Details.
- [ ] `@WebMvcTest` per endpoint.
- [ ] `CartServiceTest`: unit tests (JUnit 5 + Mockito, repositories mocked) for the service logic (unknown cart or record, delegation to the domain rules). PIT mutates `service` using unit tests only (Task 33).
- [ ] Service integration test for add → change quantity → remove → total.

**Verification:**
- [ ] Tests pass: `./gradlew :app:test`

**Dependencies:** 15, 21

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/java/.../service/CartService.java`
- `app/src/main/java/.../controller/CartController.java`
- `app/src/main/java/.../controller/dto/CartDto.java`
- `app/src/test/java/.../controller/CartControllerTest.java`
- `app/src/test/java/.../service/CartServiceTest.java`
- `app/src/test/java/.../service/CartServiceIntegrationTest.java`

**Estimated scope:** Medium
