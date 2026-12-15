# Task 15: API conventions and common error format

**Priority:** HIGH

[tag:phase-1] [tag:api] [tag:M]

**Description:** Fix the API's shared rules before any endpoint exists, because Pact contracts and OpenAPI checks will freeze them: error format, pagination envelope, money representation and naming.

**Acceptance criteria:**
- [ ] `docs/api-conventions.md`: errors as RFC 9457 Problem Details, pagination envelope (`content`, `page`, `size`, `totalElements`, `totalPages`; `page` is zero-based, as in Spring Data), prices and totals as decimal strings, identifiers (numeric for records, UUID for carts), camelCase JSON, `/api` prefix.
- [ ] Global exception handler produces the common error format for 400, 404 and 500 (500 never leaks stack traces or internal messages).
- [ ] `@WebMvcTest` covers each error status and its body shape.

**Verification:**
- [ ] Tests pass: `./gradlew :app:test`
- [ ] Manual check: conventions doc reviewed by the owner (it is hard to change later).

**Dependencies:** 05, C2

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/api-conventions.md`
- `app/src/main/java/.../api/error/GlobalExceptionHandler.java`
- `app/src/test/java/.../api/error/GlobalExceptionHandlerTest.java`

**Estimated scope:** Medium
