# Task 15: API conventions and common error format

**Priority:** HIGH

[tag:phase-1] [tag:api] [tag:M]

**Description:** Fix the API's shared rules before any endpoint exists, because Pact contracts and OpenAPI checks will freeze them: error format, pagination envelope, money representation and naming.

**Acceptance criteria:**
- [x] `docs/api-conventions.md`: errors as RFC 9457 Problem Details, pagination envelope (`content`, `page`, `size`, `totalElements`, `totalPages`; `page` is zero-based, as in Spring Data), prices and totals as decimal strings, identifiers (numeric for records, UUID for carts), camelCase JSON, `/api` prefix.
- [x] Global exception handler produces the common error format for 400, 404 and 500 (500 never leaks stack traces or internal messages).
- [x] `@WebMvcTest` covers each error status and its body shape.

**Verification:**
- [x] Tests pass: `./gradlew :app:test`
- [x] Manual check: conventions doc reviewed by the owner (it is hard to change later). Approved 2026-12-16 ("Accept all eleven", see Owner answer below).

**Dependencies:** 05, C2

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/api-conventions.md`
- `app/src/main/java/.../api/error/GlobalExceptionHandler.java`
- `app/src/test/java/.../api/error/GlobalExceptionHandlerTest.java`

**Estimated scope:** Medium

---

## Handoff (round 1, worker)

**Implementation summary.** Added the API's common error format and wrote the conventions down.
- `GlobalExceptionHandler` (`@RestControllerAdvice`, extends Spring MVC's `ResponseEntityExceptionHandler`): Spring's own exceptions (type mismatch, missing parameter, unreadable body, unknown path, wrong method, validation...) already become Problem Details with the right 4xx; the class adds `ResourceNotFoundException` → 404, `InvalidRequestException` → 400, a catch-all `Exception` → 500 (logged with the full stack trace server-side), and overrides `createResponseEntity` so every body gets `instance` = request path (no query string; Spring 7.1 no longer fills it in) and every 5xx gets one fixed `detail`, whichever handler built it (covers `ErrorResponseException`/`ResponseStatusException` with a 5xx and Spring's own 500s).
- `ResourceNotFoundException(resource, id)` and `InvalidRequestException(detail)`: plain `RuntimeException`s with no HTTP types, so services can throw them without depending on Spring MVC.
- `docs/api-conventions.md`: paths and versioning (`/api`, no version), JSON (camelCase, members always present, `null` not omitted, arrays never null), identifiers (record int64 number, cart random UUID string; malformed → 400, unknown → 404), money (decimal string, exactly two decimals, `^\d+\.\d{2}$`, `BigDecimal`, HALF_EVEN), pagination (zero-based `page`, `size` default 20, max 100, capped; envelope `content`/`page`/`size`/`totalElements`/`totalPages`; page past the end and no match = 200 empty; stable order with `id` tie-breaker; own DTO, not Spring Data `Page`), query parameters and filters, Problem Details (members, status code table, what is contract and what is not), methods and success codes (201 + `Location` for cart creation, cart operations return the whole cart), and the one known limit.
- ADR 0008 records the three expensive-to-change choices and their alternatives; indexed in `docs/adr/README.md`; linked from the handler Javadoc and the conventions doc.

**Files changed.**
- `app/src/main/java/io/github/carlosolles/vinylshop/api/error/GlobalExceptionHandler.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/api/error/ResourceNotFoundException.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/api/error/InvalidRequestException.java` (new)
- `app/src/main/java/io/github/carlosolles/vinylshop/api/error/package-info.java` (new)
- `app/src/test/java/io/github/carlosolles/vinylshop/api/error/GlobalExceptionHandlerTest.java` (new)
- `docs/api-conventions.md` (new), `docs/adr/0008-api-conventions.md` (new), `docs/adr/README.md` (index row)
- this card

**Tests and results** (local, JDK 25.0.5.1, Docker engine running):
- `./gradlew :app:test --tests '*GlobalExceptionHandlerTest'`: 11/11 passed.
- `./gradlew :app:test --rerun`: 27/27 passed, 0 skipped (ApplicationConfigTest 2, ApplicationIntegrationTest 4, ApplicationSmokeTest 4, StaticFrontendTest 5, GlobalExceptionHandlerTest 11, PostgresImageInSyncTest 1).
- `./gradlew build`: BUILD SUCCESSFUL (frontend tests and build, api-tests compile).
- Mutation check by hand: removing the 5xx `setDetail` line makes `serverErrorBuiltBySpringItselfAlsoHidesItsDetail` fail (1/11); restored.

**What the test covers.** 404 (strict JSON equality), 400 from `InvalidRequestException` (strict), malformed path id and non-numeric query parameter (detail names the parameter), missing required parameter, unreadable JSON body (no parser message), unknown `/api` path → 404, wrong method → 405 with `Allow`, unexpected exception → 500 (strict; no secret, no class names), Spring-built 5xx with an internal detail → hidden, and successful responses left untouched. Every error asserts `application/problem+json` and exactly the keys `title`, `status`, `detail`, `instance`. A nested test-only `ProbeController` stands in for real endpoints; Spring Boot's `TestTypeExcludeFilter` keeps nested classes of test classes out of component scanning, so it never reaches other contexts or the OpenAPI spec.

**Skills used.** None invoked through the Skill tool. Their practices were applied by hand: source-checked APIs (looked up `ResponseEntityExceptionHandler`, `HttpEntityMethodProcessor`, `AbstractJsonContentAssert` in the Spring 7.1.0 sources in the Gradle cache), a red-first run (10/11 failed on `type`, then adjusted), and an ADR for the decision (ADR 0008).

**Decisions.**
- `type` is **omitted** (RFC 9457 §3.1.1: absent = `about:blank`). Spring Framework 7's Jackson mixin drops it when it is `about:blank`; writing it out would need a custom serialiser for no gain. Custom problem types can be added later as a non-breaking change. Flagged for the owner's review of the doc.
- Every 5xx (not only 500) gets the fixed detail.
- `instance` is the path without the query string.
- The wording of `detail` is explicitly **not** part of the contract (Pact/API tests match it by type), so messages can improve later.
- Unknown non-API paths (e.g. `/missing.html`) also get a 404 Problem Details instead of Boot's whitelabel page; consistent, and no page links to missing files.
- No `spring-boot-starter-validation` added: `app/build.gradle.kts` and the catalog are owned by Task 16 this round, and nothing here needs it. The doc says Task 17 adds it; its 400s go through the same handler.

**PR.** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/28 (branch `feat/15-api-conventions`).

**Documentation changes.** `docs/api-conventions.md`, ADR 0008 and the ADR index. CLAUDE.md is not changed because no command changed. `app/README.md` is not owned; it could link the conventions later.

**Remaining issues.**
- Verification "conventions doc reviewed by the owner" is still open (manual, owner only). Points worth the owner's attention: omitted `type`, members always present with `null`, `201` + `Location` for cart creation and `200` + whole cart for item operations, unknown query parameters ignored.
- Errors raised before Spring MVC (filters, container-rejected requests) still use Boot's `/error` format; documented as a limit (no filters in v1).

---

## Review (round 1, reviewer): NEEDS-OWNER

**Verdict:** technically sound; not merged. Waiting for the owner's review of `docs/api-conventions.md` (the open Verification box) and the decisions below. One small doc inaccuracy (R1) should be fixed in the same follow-up round as the owner's answers.

**Scope checked.** `git diff --name-only main...HEAD`: only owned paths (`app/.../api/error/**` main and test, `docs/api-conventions.md`, ADR 0008, ADR index, this card). Nothing in domain, migrations, the version catalog, `app/build.gradle.kts` or `.github/workflows/**`. No secrets (the test's `hunter2` string is a deliberate fake to prove it never leaks).

**Tests (run by the reviewer, JDK 25.0.5.1, Docker engine running).**
- `./gradlew :app:test --rerun`: BUILD SUCCESSFUL, 27/27 passed, 0 skipped (GlobalExceptionHandlerTest 11, ApplicationConfigTest 2, ApplicationIntegrationTest 4, ApplicationSmokeTest 4, StaticFrontendTest 5, PostgresImageInSyncTest 1).
- PR #28 checks: actionlint, frontend-lint, build-and-smoke, pr-gate all SUCCESS; mergeable, state CLEAN.

**Acceptance criteria.**
- Conventions doc: covers Problem Details, the envelope (`content`, `page`, `size`, `totalElements`, `totalPages`, zero-based `page`), decimal-string money, identifiers (int64 record, random UUID cart), camelCase, `/api` prefix. Met.
- Global handler for 400, 404, 500 with no leak: met. The `createResponseEntity` override is the right hook: it also covers Spring's own 5xx and `ErrorResponseException`/`ResponseStatusException` with a 5xx, which a catch-all alone would miss; the test `serverErrorBuiltBySpringItselfAlsoHidesItsDetail` pins it.
- `@WebMvcTest` per status and shape: met, with strict JSON equality for 404, 400 and 500 and a `containsOnlyKeys` check for the rest; also 405 + `Allow` and an untouched success response.

**Five axes.** Correctness: fine; handlers go through `handleExceptionInternal`, so committed responses and observation errors behave like Spring's own. Readability: small, well-commented, Javadoc explains *why*. Architecture: exceptions carry no HTTP types, so services stay free of Spring MVC; ADR 0008 linked from the code. Security: 5xx detail fixed, cause logged server-side only, no query string in `instance`. Performance: n/a.

**Findings.**
- **R1 (Required, doc accuracy).** Section 7 says a 4xx `detail` "names the parameter, field or resource at fault". That is not what the code produces in several cases, including one this PR's own test pins: unreadable body → `"Failed to read request"`. Spring 7.1's defaults for Bean Validation are also generic: `MethodArgumentNotValidException` → `"Invalid request content."` (spring-web 7.1.0 `MethodArgumentNotValidException.java:57`), `HandlerMethodValidationException` → `"Validation failure"` (`HandlerMethodValidationException.java:75`). So `size=0` or `quantity < 1` (Task 17/22) would not name the parameter, and the frontend shows `detail` to the user. Fix either way: (a) soften the doc ("names the parameter where Spring can, otherwise a generic sentence") or (b) keep the promise and record in the doc that Task 17 overrides `handleMethodArgumentNotValid` / `handleHandlerMethodValidationException` to build a sentence from the first violation. Recommendation: (b), since the plan's v3 bug scenario relies on a useful `detail`.
- **Consider (doc).** `instance` drops the query string because "query values are user input", but `detail` for conversion errors echoes the value (`Failed to convert 'id' with value: 'abc'`). Harmless if the frontend renders `detail` as text; add one line saying so (Task 24 uses `textContent`, never `innerHTML`), or make the rationale consistent.
- **Consider (ADR).** ADR 0008 says `Status: Accepted` while the owner review is still open; `Proposed` until the owner signs off would be more accurate.
- **FYI.** The catch-all `@ExceptionHandler(Exception.class)` turns any future `@ResponseStatus`-annotated exception into a 500 (the `ExceptionHandlerExceptionResolver` runs before `ResponseStatusExceptionResolver`). No such exception exists and the doc says code throws only the two API exceptions, so no change now; worth knowing for later tasks.
- **FYI.** Unknown non-API paths (`/missing.html`) now get a JSON Problem Details 404 instead of Boot's whitelabel HTML. Consistent and tested via `/api/...`; listed below for the owner.

### Question for the owner

The conventions are hard to change once Pact (Tasks 28/29) and the OpenAPI baseline (Task 23) freeze them. Please confirm or change each item (reviewer's recommendation in brackets):
1. `type` omitted from Problem Details (RFC 9457 reads absent as `about:blank`; Spring 7 omits it). [Confirm.]
2. Error body has exactly `title`, `status`, `detail`, `instance`; no `errors`/`timestamp` extensions in v1; `detail` wording is not part of the contract; every 5xx gets one fixed `detail`. [Confirm.]
3. R1: 4xx `detail` names the field/parameter, with Task 17 overriding Spring's generic validation messages (option b), or soften the doc (option a). [b.]
4. Pagination: zero-based `page`, `size` default 20, max 100, larger values capped (not 400), response `size` shows the size used; page past the end = 200 empty. Matches Task 39. [Confirm.]
5. Money as strings with exactly two decimals (`^\d+\.\d{2}$`), HALF_EVEN rounding. [Confirm.]
6. JSON members always present with `null` instead of omitted; arrays never null. [Confirm.]
7. Cart creation `201` + `Location`; item add/change/remove return `200` with the whole cart. [Confirm.]
8. Unknown query parameters ignored (not 400). [Confirm.]
9. No version in the path (`/api`, not `/api/v1`). [Confirm.]
10. Unknown non-API paths answer JSON Problem Details 404 instead of an HTML page. [Confirm.]
11. ADR 0008 status: `Proposed` until you sign off, then `Accepted`. [Proposed now.]

After your answers, the worker applies R1 and any changes in round 2 and the reviewer re-reviews and merges.

---

## Owner answer (2026-12-16, relayed by the orchestrator)

"Accept all eleven", i.e.: (1) omit `type`; (2) members exactly `title`/`status`/`detail`/`instance`, `detail` wording not contract, one fixed 5xx detail; (3) R1 is fixed by Task 17 overriding Spring's validation messages (option b), not by softening the doc; (4) zero-based pages, size default 20, max 100, capped; (5) money as two-decimal strings, HALF_EVEN; (6) members always present as `null`, arrays never `null`; (7) cart creation 201 + `Location`, item calls 200 + whole cart; (8) unknown query parameters ignored; (9) no version in the path; (10) unknown non-API paths answer JSON 404; (11) ADR 0008 signed off: Accepted.

## Handoff (round 2, worker)

**Changes.**
- R1 (option b): `docs/api-conventions.md` section 7 now states that naming the field in Bean Validation 400s is delivered by Task 17, which overrides `handleHandlerMethodValidationException` and `handleMethodArgumentNotValid` (Spring 7.1's defaults `Validation failure` / `Invalid request content.` are named), and that no endpoint uses Bean Validation before then. The `detail` row points there and names the one real exception: an unparseable body (`Failed to read request`) has no field to name.
- Task 17 card: one acceptance criterion added requiring that override and its `@WebMvcTest` cases, per the conventions doc (the only line changed in that card).
- Reviewer "Consider" on echoed input: added a paragraph saying `detail` may quote user input and clients render it as text, never HTML (`textContent`, Task 24).
- Reviewer FYI on `@ResponseStatus`: added one rule under "In the code" (do not annotate exceptions with `@ResponseStatus`; the catch-all would make them 500).
- Doc status line: reviewed and approved by the owner on 2026-12-16. ADR 0008: `Accepted (signed off by the owner on 2026-12-16)`; it already said Accepted, and its README row is already Accepted.
- Branch updated with main (475b10e, merge commit; no force-push). No code changes in this round.

**Files changed (round 2).** `docs/api-conventions.md`, `docs/adr/0008-api-conventions.md`, `tasks/board/TODO/17 Catalogue list endpoint with pagination.md` (one line), this card.

**Tests.** `./gradlew :app:test --rerun` after merging main (now including Task 16's repository tests): BUILD SUCCESSFUL, 59/59 passed, 0 skipped. PR checks: see the PR.

---

## Review (round 2, reviewer): APPROVED

- **Owner answer:** recorded faithfully. All eleven items match the round 1 question and the reviewer's recommendations, and the Verification box is ticked with the date and the owner's words.
- **R1 (resolved, option b):** the doc now names Spring 7.1's generic validation details, assigns the field-naming override to Task 17 and states the one real exception (an unparseable body). The Task 17 card got exactly one acceptance line that matches the doc. Checked against spring-web 7.1.0 sources (`MethodArgumentNotValidException.java:57`, `HandlerMethodValidationException.java:75`).
- **Consider items:** acted on. The doc adds a paragraph saying `detail` may echo user input and must be rendered as text (`textContent`, Task 24), and a rule against `@ResponseStatus` exceptions, so the catch-all cannot turn them into a 500. ADR 0008 is `Accepted (signed off by the owner on 2026-12-16)` and the index row is consistent.
- **Scope:** `git diff --name-only origin/main...HEAD` lists only owned paths: `api/error/**` (main and test), `docs/api-conventions.md`, ADR 0008, the ADR index, the 15 card and the one-line Task 17 card change the orchestrator assigned for this round. No code changed in round 2. No secrets.
- **Tests (run by the reviewer after merging main 475b10e):** `./gradlew :app:test --rerun`: 59/59 passed, 0 skipped.
- No blocking findings.
