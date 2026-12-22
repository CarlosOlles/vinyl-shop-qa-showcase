# Task 22: Cart API endpoints

**Priority:** HIGH

**Issue:** #12

[tag:phase-1] [tag:backend] [tag:M]

**Description:** REST endpoints for the cart: create, read, add item, change quantity, remove item, all returning the cart with its total.

**Acceptance criteria:**
- [x] `POST /api/carts`, `GET /api/carts/{id}`, `POST /api/carts/{id}/items`, `PUT /api/carts/{id}/items/{recordId}`, `DELETE /api/carts/{id}/items/{recordId}`.
- [x] Unknown cart or record → 404; malformed cart id (not a UUID) or quantity < 1 → 400; all in Problem Details.
- [x] `@WebMvcTest` per endpoint.
- [x] `CartServiceTest`: unit tests (JUnit 5 + Mockito, repositories mocked) for the service logic (unknown cart or record, delegation to the domain rules). PIT mutates `service` using unit tests only (Task 33).
- [x] Service integration test for add → change quantity → remove → total.

**Verification:**
- [x] Tests pass: `./gradlew :app:test`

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

## Handoff (round 1, backlog-worker)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/48

**Summary:** Five cart endpoints, each answering with the whole cart (`id`, `items` with `lineTotal`, `total`; amounts as two-decimal strings). `CartService` holds the transactions and the 404s; `CartRepository` gained a one-query read (cart, lines, records) and a locking read for changes.

**Files changed:**
- New: `service/CartService.java`, `controller/CartController.java`, `controller/dto/CartDto.java` (with nested `ItemDto`), `AddCartItemRequest.java`, `ChangeCartItemQuantityRequest.java`.
- Changed: `repository/CartRepository.java` (`findWithLinesById`, `findForUpdate`, `lockById`), `domain/CartLine.java` (`amount()` is now public), `application.yml` (strict JSON integers).
- Tests: `CartServiceTest` (14 unit), `CartServiceIntegrationTest` (4), `CartControllerTest` (`@WebMvcTest`, every endpoint), `CartApiDocsTest` (OpenAPI spec), 3 more in `CartRepositoryTest`.
- Docs: `docs/api-conventions.md` (sections 2, 7, 8), `app/README.md` (endpoints, curl examples).

**Tests:** `./gradlew build` (includes `:app:test`): app 319 tests, 0 failures, 0 errors, 0 skipped; frontend 35 passed. The packaged jar was also run against a throwaway PostgreSQL: create, add, change, remove, 404s and 400s with curl, and 8 parallel adds of one record gave quantity 8.

**Points from the Task 21 review:**
- Concurrent changes: `findForUpdate` locks the cart row (`PESSIMISTIC_WRITE`), so changes to one cart run one after the other: no lost update and no violation of the deferred unique constraint at commit. No `@Version`, because it would make a double click an error the client has to retry.
- The lock and the fetch are two statements on purpose. A single locking join was tried and failed `simultaneousAddsOfTheSameNewRecordBothCount` with a duplicate key: after waiting, PostgreSQL re-reads only the locked row, not the joined lines.
- N+1: `findWithLinesById` loads everything in one query, asserted with Hibernate's statement count.
- Class-level `ObjectError` prefix (Task 17): no class-level constraint added, so not touched.

**Decisions to check in review:**
- `PUT`/`DELETE` on a record that is not in the cart is a 404 ("Cart item 7 was not found."), so a repeated `DELETE` is a 404. The card and the conventions did not spell this out; documented in section 8. Task 27 should treat it as "already gone".
- `quantity` is required on `POST .../items` (no default of 1).
- Item quantity overflow past the 32-bit maximum is a 400, not a 500.
- `application.yml` now rejects `1.5`, `"2"` and `""` where an integer is expected, for every request body in the app; Jackson's defaults turned them into 1, 2 and null.

**Red seen first:** `CartServiceTest` did not compile before `CartService` and the repository methods existed; with a plain query and no lock, `CartServiceIntegrationTest` failed 4/4 (lazy loading, duplicate key) and the one-query test failed; `1.5`, `"2"` and `""` failed before the Jackson setting. The other `CartControllerTest` and `CartApiDocsTest` cases were written before the controller, but were not observed failing on their own: the run without the controller stopped at a compile error in `CartDto`.

**Skills used:**
- test-driven-development: tests written before each slice, with the red runs listed above.
- incremental-implementation: slices service, repository and concurrency, web layer, JSON strictness, docs; tests run after each.
- api-and-interface-design: contract fixed in `CartControllerTest` with strict JSON; input and output types separate; retry behaviour of `POST` and `DELETE` documented.
- source-driven-development: Spring Data JPA locking, PostgreSQL 18 Read Committed and Spring Boot Jackson properties checked in the official docs, URLs in the comments.

Considered and not invoked: security-and-hardening (no auth or secrets; input validation is covered by the API skill and the tests), documentation-and-adrs (docs are not the main deliverable).

**Remaining notes:**
- `UUID.fromString` accepts short forms such as `1-1-1-1-1`, so that id is a 404, not a 400. Harmless; left as Spring does it.
- `CLAUDE.md` needs no change: no new command.
