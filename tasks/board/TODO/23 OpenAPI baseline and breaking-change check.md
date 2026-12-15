# Task 23: OpenAPI baseline and breaking-change check

**Priority:** MEDIUM

**Issue:** #8, #9, #10, #11, #12

[tag:phase-1] [tag:contract] [tag:M]

**Description:** Commit the generated OpenAPI spec as `docs/openapi.yaml` and fail the build when the live spec introduces a breaking change against it (decision D6).

**Why the spec is generated from a test:** springdoc builds the spec from the running application, and the application cannot start without PostgreSQL (datasource and Flyway run at startup). The springdoc Gradle plugin starts the app with `bootRun`, which would need a database during the build. Instead, a `@SpringBootTest` with the shared Testcontainers PostgreSQL (Task 05) calls `/v3/api-docs.yaml` and writes the result to the build directory. The build then needs Docker, as the integration tests already do, and no extra database setup.

**Acceptance criteria:**
- [ ] `OpenApiSpecExportTest` (`@SpringBootTest` + Testcontainers) writes the live spec to `app/build/openapi/openapi.yaml`; its header explains the reason above. It is tagged `openapi` (not `contract`, which Task 29 reserves for Pact): `:app:test` excludes it and only `openApiCheck` runs it.
- [ ] Gradle task `openApiCheck` runs that export and compares the result with `docs/openapi.yaml` using `openapi-diff` (OpenAPITools; library or CLI, version checked in official docs). **Any** difference fails, as with the committed pacts (D11), so the baseline the API E2E tests validate against (Task 30) is never stale. The message says which kind it is: a breaking change (needs a deliberate decision, explained in the PR) or a non-breaking one (run `./gradlew updateOpenApiBaseline` and commit the result).
- [ ] Gradle task `updateOpenApiBaseline` copies the exported spec over `docs/openapi.yaml`.
- [ ] `check` depends on `openApiCheck`, so `./gradlew build` and the PR pipeline run it.
- [ ] The baseline covers every v1 endpoint: list, detail, facets, filters/search parameters, cart.
- [ ] Documented in `docs/test-strategy.md`: how the spec is generated, and how to update the baseline on purpose.

**Verification:**
- [ ] `./gradlew openApiCheck` passes on the current code.
- [ ] Manual check: renaming a response field makes it fail as breaking; adding one makes it fail as non-breaking, and `updateOpenApiBaseline` fixes it (then revert both).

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
