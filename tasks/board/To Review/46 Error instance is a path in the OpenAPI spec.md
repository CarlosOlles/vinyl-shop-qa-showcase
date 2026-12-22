# Task 46: Error instance is a path in the OpenAPI spec

**Priority:** HIGH

**Issue:** #8, #9, #10, #11, #12

[tag:phase-1] [tag:contract] [tag:bug] [tag:XS]

**Description:** Bug found by the API E2E suite (Task 30). `docs/openapi.yaml` declares `ProblemDetail.instance` as `format: uri` (an absolute URL), but the API answers the request path (`/api/records/42`), as `docs/api-conventions.md` section 7 says. Every error response therefore fails validation against the spec. The spec is wrong, not the API: the owner decided on 2026-12-22 to correct the spec and leave the responses as they are.

**Acceptance criteria:**
- [x] The generated spec declares `ProblemDetail.instance` as `format: uri-reference`, checked by a test written first and seen failing.
- [x] `docs/openapi.yaml` is updated with `./gradlew updateOpenApiBaseline`; that line is the only change in it.
- [x] No API response changes.
- [x] The PR explains the deliberate contract change.

**Verification:**
- [x] `./gradlew build` passes, `openApiCheck` included.

**Dependencies:** 23

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/java/.../` (OpenAPI configuration)
- `app/src/test/java/.../controller/RecordApiDocsTest.java`
- `docs/openapi.yaml`

**Estimated scope:** XS

---

## Handoff (round 1, 2026-12-22)

**What changed:** a springdoc `OpenApiCustomizer` sets the format of `ProblemDetail.instance` to `uri-reference` in the generated spec. `ProblemDetail` is a Spring class, so it cannot be annotated. `type` and the `properties` map are untouched.

**Files**
- `app/src/main/java/.../api/error/ProblemDetailOpenApiConfiguration.java` (new)
- `app/src/test/java/.../controller/RecordApiDocsTest.java`: one test, header updated
- `docs/openapi.yaml`: one line, written by `./gradlew updateOpenApiBaseline`

**Tests**
- Red: `errorInstanceIsDocumentedAsAUriReference` failed with expected `uri-reference`, was `uri`; the other 5 tests in the class passed.
- `./gradlew openApiCheck` against the old baseline failed as `BREAKING CHANGE` at line 540, that line only being different. This is the deliberate change the owner approved.
- `./gradlew build` after the baseline update: successful, `openApiCheck` included; `:app:test` 335 tests and frontend 136, 0 failed, 0 skipped.
- Not run: the API E2E suite of Task 30, which found the bug and is not on `main` yet.

**No response changes:** the customizer only touches the generated document. `GlobalExceptionHandlerTest`, which pins the real `instance` paths, passes unmodified.

**Skills used**
- test-driven-development: the test was seen failing before the customizer existed.
- source-driven-development: springdoc 3.3.0 (`OpenApiCustomizer`, https://springdoc.org/faq.html) and RFC 9457 section 3.1.5, whose JSON Schema also uses `uri-reference`.
- api-and-interface-design: contract change limited to the one wrong format.
- incremental-implementation: test, customizer, baseline, each checked in turn.

**Documentation:** `docs/api-conventions.md` section 7 already says `instance` is the request path; no new command or setting, so nothing else changes.

**Remaining issues:** none known.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/59
