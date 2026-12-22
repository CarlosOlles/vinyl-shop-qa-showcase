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

---

## Review report (round 1, 2026-12-22)

**Verdict: APPROVED.** No blocking findings. Reviewed at `7c3179a`.

**Acceptance criteria**
- `instance` is `format: uri-reference` in the generated spec, pinned by `errorInstanceIsDocumentedAsAUriReference`. Setting the customizer back to `uri` in a scratch copy fails that test and no other in the class.
- `docs/openapi.yaml` differs from `main` in that one line.
- No response changes: the customizer edits only the generated document. A running app still answers `"instance":"/api/records/999999"`.
- The PR explains the deliberate contract change.

**Evidence (run by the reviewer)**
- `./gradlew build`: successful, but its tasks were up to date, so the tests were forced: `./gradlew :app:test --rerun :app:openApiExport --rerun :app:openApiCheck` ran 335 tests, 0 failed, 0 skipped, and `openApiCheck` passed. The frontend tests were not rerun (no frontend change).
- Task 30's suite (commit `5e73bc2`, not committed here) against this branch's app in a separate Compose project: 39 tests, 16 failed with the spec from `main`, 0 failed with this spec.

**Other checks**
- Sources checked: RFC 9457 section 3.1.5 allows a relative reference and its JSON Schema uses `uri-reference`; the springdoc FAQ documents the `OpenApiCustomizer` bean. The project has no `GroupedOpenApi`, which such a bean would not cover.
- If `ProblemDetail` ever leaves the spec, the customizer fails loudly instead of silently doing nothing.
- Only owned paths changed, no secrets. `docs/api-conventions.md` section 7 already describes `instance` as the request path, so no other documentation is needed.
- The worker's skill record is present and matches the change.

**FYI:** `ProblemDetail.type` keeps `format: uri`, while the RFC's schema uses `uri-reference` there too. The API sends no relative `type`, so nothing fails today.

**Skills used:** code-review-and-quality, test-driven-development, source-driven-development, api-and-interface-design.
