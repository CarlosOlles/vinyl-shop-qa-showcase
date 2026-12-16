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
