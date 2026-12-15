# Task 05: First integration test with Testcontainers

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** The first real test of the pyramid: a `@SpringBootTest` against a real PostgreSQL started by Testcontainers. It proves the context loads, Flyway runs and health is `UP`, and it sets the documentation standard every later test follows.

**Acceptance criteria:**
- [ ] Testcontainers PostgreSQL wired with `@ServiceConnection` (or the current recommended mechanism), same image and version as Compose, reused by every later integration test.
- [ ] Test asserts health `UP` and that the Flyway baseline (with `unaccent`) is applied.
- [ ] Javadoc header states pyramid layer, risk covered, why this layer, what is real and what is mocked; links to ADR 0001.

**Verification:**
- [ ] Tests pass: `./gradlew :app:test`
- [ ] Manual check: the test fails if the migration is broken (try once, then revert).

**Dependencies:** 04, 12

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/build.gradle.kts`
- `app/src/test/java/.../ApplicationIntegrationTest.java`
- `app/src/test/java/.../support/PostgresTestcontainer.java`

**Estimated scope:** Small
