# Task 46: Error instance is a path in the OpenAPI spec

**Priority:** HIGH

**Issue:** #8, #9, #10, #11, #12

[tag:phase-1] [tag:contract] [tag:bug] [tag:XS]

**Description:** Bug found by the API E2E suite (Task 30). `docs/openapi.yaml` declares `ProblemDetail.instance` as `format: uri` (an absolute URL), but the API answers the request path (`/api/records/42`), as `docs/api-conventions.md` section 7 says. Every error response therefore fails validation against the spec. The spec is wrong, not the API: the owner decided on 2026-12-22 to correct the spec and leave the responses as they are.

**Acceptance criteria:**
- [ ] The generated spec declares `ProblemDetail.instance` as `format: uri-reference`, checked by a test written first and seen failing.
- [ ] `docs/openapi.yaml` is updated with `./gradlew updateOpenApiBaseline`; that line is the only change in it.
- [ ] No API response changes.
- [ ] The PR explains the deliberate contract change.

**Verification:**
- [ ] `./gradlew build` passes, `openApiCheck` included.

**Dependencies:** 23

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/java/.../` (OpenAPI configuration)
- `app/src/test/java/.../controller/RecordApiDocsTest.java`
- `docs/openapi.yaml`

**Estimated scope:** XS
