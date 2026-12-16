# Task 16: Catalogue data model and seed data

**Priority:** HIGH

**Issue:** #8, #10, #11

[tag:phase-1] [tag:backend] [tag:M]

**Description:** The `record` table, its JPA entity and repository, deterministic seed data designed for edge cases, and the test data builders every later integration and contract test reuses, so every test layer can rely on known data.

**Acceptance criteria:**
- [x] Migration `V2__create_record.sql` with artist, title, year, label, style, format, price (`numeric(10,2)`), stock; constraints (price ≥ 0, stock ≥ 0).
- [x] Seed migration `V3__seed_catalogue.sql` covers: accents and ñ (`Camarón`, `Peña`), special characters (`AC/DC`, `'`, `%`), years on filter boundaries, same artist on several labels, stock 0 and stock 1, and enough records for at least three pages at the default page size.
- [x] `support/TestDataBuilders.java` creates records for tests that need their own data; the cleanup rule is documented in its header (tests never modify seed rows; data they create is removed after each test or rolled back).
- [x] `@DataJpaTest` with Testcontainers checks the mapping and the constraints.

**Verification:**
- [x] Tests pass: `./gradlew :app:test`

**Dependencies:** 05, C2

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/resources/db/migration/V2__create_record.sql`
- `app/src/main/resources/db/migration/V3__seed_catalogue.sql`
- `app/src/main/java/.../domain/Record.java`
- `app/src/main/java/.../repository/RecordRepository.java`
- `app/src/test/java/.../repository/RecordRepositoryTest.java`
- `app/src/test/java/.../support/TestDataBuilders.java`

**Estimated scope:** Medium

## Handoff (round 1, backlog-worker)

**Summary.** Added the `record` table (V2) with named check constraints, a 66-row deterministic seed (V3) built around the edge cases later tasks need, the `Record` entity with a `Format` enum (`LP`, `EP`, `SINGLE`, stored by name), `RecordRepository` (plain `JpaRepository`; filters and search come in Tasks 19 and 20), `TestDataBuilders` with the cleanup rule in its header, and two `@DataJpaTest` classes on the Testcontainers PostgreSQL.

**Files changed.**
- `app/src/main/resources/db/migration/V2__create_record.sql`, `V3__seed_catalogue.sql`
- `app/src/main/java/io/github/carlosolles/vinylshop/domain/Record.java`, `domain/Format.java`
- `app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordRepository.java`
- `app/src/test/java/io/github/carlosolles/vinylshop/repository/RecordRepositoryTest.java`, `repository/CatalogueSeedDataTest.java`
- `app/src/test/java/io/github/carlosolles/vinylshop/support/TestDataBuilders.java`
- `gradle/libs.versions.toml` and `app/build.gradle.kts`: one alias and one `testImplementation` line for `spring-boot-starter-data-jpa-test` (ownership of those lines granted by the orchestrator). In Boot 4, `@DataJpaTest` left `spring-boot-test-autoconfigure` for its own module; sources: the starters table at https://docs.spring.io/spring-boot/reference/using/build-systems.html and the "test starters" table in https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide. Packages used (checked by compiling): `org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest`, `org.springframework.boot.jpa.test.autoconfigure.TestEntityManager`, `org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase`.

**Tests and results.**
- `./gradlew :app:test --tests '*RecordRepositoryTest' --tests '*CatalogueSeedDataTest'`: 32/32 passed (Flyway applied V1-V3 on the container).
- `./gradlew build`: BUILD SUCCESSFUL; `:app:test` 48/48 passed, 0 skipped, 0 failures (includes `ApplicationIntegrationTest`, which validates the entity against the schema in the full context).
- `RecordRepositoryTest` (22): full round trip with `clear()`, price scale kept (`"19.90"`), format stored by name, column rounding of a third decimal (10.005 -> 10.01, documented edge case), inclusive lower bounds (price 0.00, stock 0), maximum price, and 16 rejected cases (each check constraint by name, numeric overflow, varchar length, every NOT NULL by column) plus an unknown format inserted through JDBC.
- `CatalogueSeedDataTest` (10): count 66 and a partial last page at size 20, deterministic id 1, Jazz > 20 rows, accents/ñ, `AC/DC`, `'`, `%`, years 1969/1970/1975/1980/1981, Miles Davis on several labels, stock 0 and 1, every format, two-decimal prices including `19.90` and `25.00`.

**Skills used.** source-driven-development (Boot 4 test starter checked against the official docs), test-driven-development principles for the constraint tests.

**Decisions.**
- Entity name `Record` as on the card; it shadows `java.lang.Record` where imported (noted in its Javadoc). Rename to e.g. `VinylRecord` if the reviewer prefers; nothing else depends on it yet.
- `format` is an enum (Task 19 needs "unknown format -> 400"); the DB check lists the same values.
- Extra constraints beyond the card: non-blank text and `year BETWEEN 1900 AND 2100`.
- Ids are `GENERATED ALWAYS AS IDENTITY`; seed rows get 1..66 in file order on a fresh database.
- `@AutoConfigureTestDatabase(replace = NONE)` is explicit so the slice keeps the container datasource.
- Default page size 20 in the seed test follows issue #8; Task 15 fixes it in `docs/api-conventions.md`. If Task 15 picks another value, the constant in `CatalogueSeedDataTest` and the V3 header must follow.

**Documentation.** The seed guarantees are documented in the V3 header, the constraints in V2, the cleanup rule in the `TestDataBuilders` header. No CLAUDE.md command changed (`./gradlew :app:test` already listed). `app/README.md` is not owned by this task, so the data model is not described there; consider a line in a later task.

**Remaining issues.** None known.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/27 (pr-gate green on f7b1ac8; branch up to date with main at handoff).

## Review (round 1, reviewer): APPROVED

**Scope.** PR #27, branch `feat/16-catalogue-data-model` after merging `main` (1a60e9b, Task 40) into it. Files: the two migrations, `domain/Record.java`, `domain/Format.java`, `repository/RecordRepository.java`, `RecordRepositoryTest`, `CatalogueSeedDataTest`, `support/TestDataBuilders.java`, one alias in `gradle/libs.versions.toml`, one `testImplementation` line in `app/build.gradle.kts`, and this card. All of them are within the owned paths. Nothing touches `api/error/**`, `docs/api-conventions.md`, `.github/workflows/**` or `tasks/orchestration/**`.

**Acceptance criteria.**
- V2: every required column is present, with `price numeric(10,2)` and the named checks `price >= 0` and `stock >= 0`. There are extra checks for non-blank text, the year range and known formats. Each one is named, commented and tested. Met.
- V3: 66 rows, which I recounted by section: Jazz 23, Flamenco 8, Rock 20, Soul/Pop 7, Electronic 5, Hip Hop 3. That is 3 full pages plus a partial 4th at size 20. The seed has Camarón, Peña and Niña, plus `AC/DC`, several apostrophes and `100% Colombian`. The boundary years have 1969 x2, 1970 x2, 1975 x2, 1980 x4 and 1981 x1. Miles Davis is on 3 labels, and AC/DC, Joy Division and The Beatles are each on 2. Stock 0 and stock 1 each appear on several rows. Every format is there, and the prices include 19.90 and 25.00. Met.
- `TestDataBuilders`: the defaults are valid and match no seed value. The header documents the cleanup rule: seed rows are never modified, a test's own data is rolled back or deleted in `@AfterEach`, and tests never depend on the order of generated ids. Met.
- `@DataJpaTest` runs on the Testcontainers PostgreSQL with `replace = NONE`. It checks the round trip after `clear()`, the scale, that the enum is stored by name, rounding, the inclusive bounds and the maximum value. It also checks 16 rejections, each asserting the constraint or column that fired, and an unknown format written over JDBC. Met.

**Tests (run by the reviewer in the worktree, Docker engine running, local JDK 25).**
- `./gradlew build --rerun-tasks`: BUILD SUCCESSFUL. `:app:test` passed 48/48 with 0 skipped: ApplicationConfigTest 2, ApplicationIntegrationTest 4, ApplicationSmokeTest 4, StaticFrontendTest 5, CatalogueSeedDataTest 10, RecordRepositoryTest 22, PostgresImageInSyncTest 1.
- Mutation experiments. Each was run on its own and the files were restored afterwards. All three mutants were killed:
  - `stock >= 0` changed to `stock >= -5` in V2: "negative stock is rejected" failed.
  - Seed year 1981 changed to 1982: `yearsSitOnAndJustOutsideTheFilterBoundaries` failed.
  - `100% Colombian` changed to `100 Colombian`: `specialCharactersArePresentForLiteralSearch` failed.
  - A first, combined attempt (`stock > 0`) broke V3 itself, because the seed has stock-0 rows, so it showed nothing. I discarded it.

**Five axes.**
- Correctness: the entity matches the schema (Hibernate `ddl-auto: validate`, and the context starts in ApplicationIntegrationTest). With `GENERATED ALWAYS AS IDENTITY`, the seed ids are deterministic on a fresh database. The note about rolled-back inserts consuming identity values is correct and appears in the builder header.
- Readability: the code is small and clear, and the comments explain why rather than what. The test headers meet F7 (layer, risk, why this layer, what is real and what is mocked).
- Architecture: the database is the single source of the data rules, and the `Format` enum and the check list point to each other. The repository is a plain `JpaRepository`, and queries are left to Tasks 19 and 20, which is the right scope.
- Security: there is no user input and no secrets. The only raw SQL is a constant in a test.
- Performance: not applicable. 66 rows; paging comes from Spring Data.
- CONSTRAINTS.md floor F1-F9: nothing skipped, no fixed waits, no suppressions, no stubs.

**Worker's flagged points.**
- Entity named `Record`: accepted. Application code never refers to `java.lang.Record` by name (`record` declarations do not need it), so in practice the shadowing only matters inside `domain` and in files that import the entity. The Javadoc records the choice. A rename would only add churn now.
- Seed test assumes a default page size of 20: correct. It matches the owner's decision in Task 39 (default 20, max 100). If that ever changes, the constant and the V3 header are the two places to update, as the handoff says.

**Findings.** None blocking.
- FYI: `app/README.md` does not describe the data model yet. That file is outside this task's owned paths, and V2, V3 and the builder header document the model where it lives. A later API task can add a line there.
- Nit: the Javadoc on `CatalogueSeedDataTest.DEFAULT_PAGE_SIZE` says Task 15 fixes the value; the owner decision is recorded in Task 39. This is harmless.

**Documentation.** It is accurate. No new command was added (`./gradlew :app:test` is already in CLAUDE.md), so leaving CLAUDE.md unchanged is correct.

**Verdict: APPROVED.**
