# Task 16: Catalogue data model and seed data

**Priority:** HIGH

**Issue:** #8, #10, #11

[tag:phase-1] [tag:backend] [tag:M]

**Description:** The `record` table, its JPA entity and repository, deterministic seed data designed for edge cases, and the test data builders every later integration and contract test reuses, so every test layer can rely on known data.

**Acceptance criteria:**
- [ ] Migration `V2__create_record.sql` with artist, title, year, label, style, format, price (`numeric(10,2)`), stock; constraints (price ≥ 0, stock ≥ 0).
- [ ] Seed migration `V3__seed_catalogue.sql` covers: accents and ñ (`Camarón`, `Peña`), special characters (`AC/DC`, `'`, `%`), years on filter boundaries, same artist on several labels, stock 0 and stock 1, and enough records for at least three pages at the default page size.
- [ ] `support/TestDataBuilders.java` creates records for tests that need their own data; the cleanup rule is documented in its header (tests never modify seed rows; data they create is removed after each test or rolled back).
- [ ] `@DataJpaTest` with Testcontainers checks the mapping and the constraints.

**Verification:**
- [ ] Tests pass: `./gradlew :app:test`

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
