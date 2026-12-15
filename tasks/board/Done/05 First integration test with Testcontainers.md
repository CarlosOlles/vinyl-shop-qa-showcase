# Task 05: First integration test with Testcontainers

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** The first real test of the pyramid: a `@SpringBootTest` against a real PostgreSQL started by Testcontainers. It proves the context loads, Flyway runs and health is `UP`, and it sets the documentation standard every later test follows.

**Acceptance criteria:**
- [x] Testcontainers PostgreSQL wired with `@ServiceConnection` (or the current recommended mechanism), same image and version as Compose, reused by every later integration test.
- [x] Test asserts health `UP` and that the Flyway baseline (with `unaccent`) is applied.
- [x] Javadoc header states pyramid layer, risk covered, why this layer, what is real and what is mocked; links to ADR 0001.

**Verification:**
- [x] Tests pass: `./gradlew :app:test`
- [x] Manual check: the test fails if the migration is broken (try once, then revert).

**Dependencies:** 04, 12

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/build.gradle.kts`
- `app/src/test/java/.../ApplicationIntegrationTest.java`
- `app/src/test/java/.../support/PostgresTestcontainer.java`

**Estimated scope:** Small

## Handoff (round 1)

**Summary:** First real-database test. `support/PostgresTestcontainer` is a `@TestConfiguration` that declares a `PostgreSQLContainer` (Testcontainers 2.0.5, `org.testcontainers.postgresql`) as a Spring bean with `@ServiceConnection`, image `postgres:18.7-alpine` (same as Compose). It is a bean rather than a JUnit `@Container` field because Spring starts it before other beans and stops it when the cached context closes, so every test class with the same configuration shares one context and one container (Spring Boot reference, "Testcontainers"). Later tests reuse it with `@Import(PostgresTestcontainer.class)`. `ApplicationIntegrationTest` starts the full context on it and asserts: health `UP` including `components.db` `UP` with `database: PostgreSQL`; `flyway_schema_history` has `V1__baseline.sql` with `success = true`; `unaccent` is in `pg_extension` and `unaccent('Camarón') = 'Camaron'`; the running server version matches the pinned image. `PostgresImageInSyncTest` (unit) fails if the container image and the Compose `postgres` image drift.

**Files changed:**
- `app/build.gradle.kts`: test deps `spring-boot-testcontainers`, `testcontainers-postgresql` (commented); header comment updated.
- `gradle/libs.versions.toml`: two aliases, no version (Boot BOM manages them: Boot 4.2.0, Testcontainers 2.0.5).
- `app/src/test/java/io/github/carlosolles/vinylshop/ApplicationIntegrationTest.java` (new)
- `app/src/test/java/io/github/carlosolles/vinylshop/support/PostgresTestcontainer.java` (new)
- `app/src/test/java/io/github/carlosolles/vinylshop/support/PostgresImageInSyncTest.java` (new)
- `app/src/test/java/io/github/carlosolles/vinylshop/ApplicationSmokeTest.java`: Javadoc now points at `ApplicationIntegrationTest` instead of "Task 05".
- `CLAUDE.md` (Commands): `:app:test` now needs a running Docker engine; how to reuse the container; single-class run.

**Tests and results** (Docker engine 29.10.2, JDK 25.0.5):
- `./gradlew :app:test --rerun`: 11/11 passed (ApplicationConfigTest 2, ApplicationIntegrationTest 4, ApplicationSmokeTest 4, PostgresImageInSyncTest 1), ~15 s with the image cached.
- `./gradlew build`: passed.
- Manual check (broken migration): changed V1 to `CREATE EXTENSION IF NOT EXISTS unaccent_missing;` -> all 4 `ApplicationIntegrationTest` tests failed (`extension "unaccent_missing" is not available`), build failed; migration reverted with `git checkout` and re-verified green.
- Manual check (image drift): changed the container constant to `postgres:18.6-alpine` -> `PostgresImageInSyncTest` failed; reverted and re-verified green.

**Skills used:** source-driven-development (Spring Boot Testcontainers reference and Testcontainers Postgres module page checked; class packages confirmed by compiling against the resolved jars), test-driven-development (negative checks above).

**Decisions:** No new ADR: this implements ADR 0001 and ADR 0007 (tests get credentials from Testcontainers). Spring-bean container plus `@Import` instead of a composed annotation, kept minimal; Testcontainers' `reuse` mode is not enabled (it needs a per-machine opt-in and would leak state between runs).

**Documentation:** CLAUDE.md Commands updated. `app/README.md` and `application.yml` (not owned) already describe the `test` profile as "Testcontainers replaces the datasource", which is now true, so no change needed there.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/16 (first commit holds only the card move because staging aborted on a stale path; squash merge makes it irrelevant).

**Remaining issues:** none. Note for Task 10: CI must run `:app:test` on a runner with Docker (GitHub-hosted Ubuntu has it).

## Review (round 1): APPROVED

**Reviewer verdict:** APPROVED, no blocking findings.

**Scope check:** PR #16 changes only owned paths (`app/src/test/**`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `CLAUDE.md` Commands, this card). `origin/main` (7f31e90, Task 13) merged into the branch without conflicts; CLAUDE.md keeps both sides.

**Acceptance criteria:**
- `@ServiceConnection` on a `PostgreSQLContainer` bean in a `@TestConfiguration` (`support/PostgresTestcontainer`), the mechanism the Spring Boot reference recommends for sharing one container per cached context; image `postgres:18.7-alpine` matches `docker-compose.yml`, and `PostgresImageInSyncTest` guards the drift. Met.
- Health `UP` asserted on `components.db` (not just the overall status), Flyway `V1__baseline.sql` success, `unaccent` installed and callable. Met.
- Javadoc headers on all new test classes give layer, risk, why this layer, real vs mocked, and link ADR 0001. Config comments in `build.gradle.kts` and `libs.versions.toml` (CONSTRAINTS F8). Met.

**Verification (run by the reviewer, Docker engine 29.10.2, JDK 25.0.5):**
- `./gradlew build --rerun-tasks`: passed; `:app:test` 11/11 (ApplicationConfigTest 2, ApplicationIntegrationTest 4, ApplicationSmokeTest 4, PostgresImageInSyncTest 1).
- Mutation: replaced `CREATE EXTENSION IF NOT EXISTS unaccent;` with `SELECT 1;` in V1 -> `unaccentExtensionIsInstalledAndWorks` failed (1 of 4), file restored. Complements the worker's broken-migration and image-drift checks.

**Findings:**
- Nit: `runsOnThePinnedPostgresVersion` uses `startsWith("18.7")`, which would also accept a hypothetical `18.70`; harmless while the tag is pinned.
- FYI: Task 10 must run `:app:test` on a runner with Docker (already noted in the handoff).

**Documentation:** CLAUDE.md Commands accurately describes the Docker requirement, reuse via `@Import(PostgresTestcontainer.class)` and the single-class run. The rationale for leaving `app/README.md` unchanged holds (it already says Testcontainers replaces the datasource in the `test` profile).
