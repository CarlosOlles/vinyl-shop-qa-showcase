# Task 23: OpenAPI baseline and breaking-change check

**Priority:** MEDIUM

**Issue:** #8, #9, #10, #11, #12

[tag:phase-1] [tag:contract] [tag:M]

**Description:** Commit the generated OpenAPI spec as `docs/openapi.yaml` and fail the build when the live spec introduces a breaking change against it (decision D6).

**Why the spec is generated from a test:** springdoc builds the spec from the running application, and the application cannot start without PostgreSQL (datasource and Flyway run at startup). The springdoc Gradle plugin starts the app with `bootRun`, which would need a database during the build. Instead, a `@SpringBootTest` with the shared Testcontainers PostgreSQL (Task 05) calls `/v3/api-docs.yaml` and writes the result to the build directory. The build then needs Docker, as the integration tests already do, and no extra database setup.

**Acceptance criteria:**
- [x] `OpenApiSpecExportTest` (`@SpringBootTest` + Testcontainers) writes the live spec to `app/build/openapi/openapi.yaml`; its header explains the reason above. It is tagged `openapi` (not `contract`, which Task 29 reserves for Pact): `:app:test` excludes it and only `openApiCheck` runs it.
- [x] Gradle task `openApiCheck` runs that export and compares the result with `docs/openapi.yaml` using `openapi-diff` (OpenAPITools; library or CLI, version checked in official docs). **Any** difference fails, as with the committed pacts (D11), so the baseline the API E2E tests validate against (Task 30) is never stale. The message says which kind it is: a breaking change (needs a deliberate decision, explained in the PR) or a non-breaking one (run `./gradlew updateOpenApiBaseline` and commit the result).
- [x] Gradle task `updateOpenApiBaseline` copies the exported spec over `docs/openapi.yaml`.
- [x] `check` depends on `openApiCheck`, so `./gradlew build` and the PR pipeline run it.
- [x] The baseline covers every v1 endpoint: list, detail, facets, filters/search parameters, cart.
- [x] Documented in `docs/test-strategy.md`: how the spec is generated, and how to update the baseline on purpose.

**Verification:**
- [x] `./gradlew openApiCheck` passes on the current code.
- [x] Manual check: renaming a response field makes it fail as breaking; adding one makes it fail as non-breaking, and `updateOpenApiBaseline` fixes it (then revert both).

**Dependencies:** 18, 20, 22

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/build.gradle.kts`
- `gradle/libs.versions.toml`
- `app/src/test/java/.../contract/OpenApiSpecExportTest.java`
- `docs/openapi.yaml`
- `docs/test-strategy.md`

**Estimated scope:** Medium

---

## Handoff (round 1, 2026-12-22)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/52

**Implementation summary:** `OpenApiSpecExportTest` (tag `openapi`) writes `/v3/api-docs.yaml` to `app/build/openapi/openapi.yaml`. `openApiCheck` compares it with the committed `docs/openapi.yaml` and fails on any difference, as `BREAKING CHANGE` or `NON-BREAKING CHANGE`, with the first differing line and openapi-diff's report. `updateOpenApiBaseline` copies the export over the baseline. `check` depends on `openApiCheck`, so `./gradlew build` and the PR pipeline run it (no workflow change). The baseline covers list (with filters and search), detail, facets and the five cart operations.

**Files changed:** `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/resources/application.yml`, `RecordDto.java`, `RecordDetailDto.java`, `RecordApiDocsTest.java`, `contract/OpenApiSpecExportTest.java` (new), `app/src/openApiDiff/java/.../contract/OpenApiBaselineCheck.java` and `OpenApiBaselineCheckTest.java` (new), `docs/openapi.yaml` (new), `docs/test-strategy.md`, `app/README.md`, `CLAUDE.md`.

**Decisions:**
- springdoc now emits OpenAPI 3.0 (openapi-diff reads nothing newer) with keys in alphabetical order. `minYear`/`maxYear` are therefore `nullable: true` instead of a type list; `RecordApiDocsTest` asserts that.
- The comparison lives in its own test suite, `app/src/openApiDiff`. springdoc 3.3.0 uses swagger-core 3.0.0 and openapi-diff 2.1.7 needs 2.2.x; on one classpath Gradle would pick a single version.
- The texts decide whether something changed, openapi-diff decides the kind. It ignores some differences (examples), which would otherwise leave the baseline stale.
- The catalogue price example was published as `"19.9"`, which the field's own pattern rejects: swagger-core drops the trailing zero of `"19.90"`. It is now `"18.95"`, pinned by a new test, so the baseline does not freeze a wrong example.
- `slf4j-nop` (runtime of that suite only) keeps SLF4J warnings out of the failure message.
- openapi-diff stays at 2.1.7, the version Task 02 checked; 2.1.8 was published on 2026-12-21.

**Tests and results:** `./gradlew clean build` passed on Windows: `:app:test` 320, `openApiDiff` 8, `openApiExport` 1; 0 failed, 0 skipped. The export was byte-identical to the baseline.

**Manual check** (reverted; the baseline came back byte-identical):
- `style` of `RecordDetail` renamed to `genre`: `openApiCheck` failed with `BREAKING CHANGE`, "Missing property: style (string)".
- A field added to `RecordDetail`: failed with `NON-BREAKING CHANGE`. After `updateOpenApiBaseline`, `openApiCheck` passed.

**Skills used:**
- `test-driven-development`: `RecordApiDocsTest` (3.0 nullable, price example), `OpenApiSpecExportTest` (3.0) and `OpenApiBaselineCheckTest` (6 of 8 against a do-nothing stub) seen failing before the change that made them pass.
- `incremental-implementation`: three slices, each run on its own: spec settings and export, comparison, Gradle wiring and baseline.
- `source-driven-development`: openapi-diff 2.1.7 README, springdoc properties page, Gradle 9.9.4 test suite and Java testing guides; URLs in the code comments.
- `api-and-interface-design`: review of the spec before freezing it, which found the price example.
- `documentation-and-adrs`: "OpenAPI baseline" section in the test strategy. No new ADR: D6 and ADR 0004 already hold the decision.

**Remaining issues:**
- The error schema in the baseline is Spring's `ProblemDetail`, which lists a `properties` map the API never sends (already noted in Task 17). Not changed here; a dedicated schema would be a deliberate baseline update.
- openapi-diff's report names removed properties but not added ones; the "First difference" line covers that.
