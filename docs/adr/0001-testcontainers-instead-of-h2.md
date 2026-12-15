# ADR 0001: Testcontainers with real PostgreSQL instead of H2

- **Status:** Accepted
- **Date:** 2026-12-15
- **Related:** [test strategy](../test-strategy.md), plan section 4 (pyramid), Task 05

## Context

The application stores its data in PostgreSQL, and several features depend on behaviour specific to it:

- Accent- and case-insensitive search uses the `unaccent` extension and PostgreSQL collation rules (`Camarón` must match `camaron`).
- Flyway migrations and seed data are written in PostgreSQL SQL.
- Filters, pagination and sorting run as database queries whose results depend on the engine's semantics (null ordering, string comparison, numeric types).

An in-memory database such as H2, even in PostgreSQL compatibility mode, implements only part of that behaviour. A test that passes on H2 can fail in production (false confidence), and a test can fail on H2 for reasons that do not exist in production (false alarms). Either outcome undermines the integration layer, whose whole purpose is to check queries against the real engine.

## Decision

Every test that touches the database (`@DataJpaTest` slices, `@SpringBootTest` service integration tests and Pact provider verification) runs against a real PostgreSQL container started with Testcontainers, from a pinned PostgreSQL image version, matching the major version used in production. The schema comes from the same Flyway migrations the application runs. H2 is not used anywhere.

## Alternatives considered

- **H2 in PostgreSQL mode.** Fast and needs no Docker, but lacks `unaccent` and differs in SQL dialect and collation. Rejected because the most important search behaviour could not be tested.
- **Embedded PostgreSQL libraries.** Real PostgreSQL without Docker, but the binaries and versions are managed outside the normal toolchain and drift from production. Rejected in favour of the standard, widely documented Testcontainers approach.
- **A shared, long-lived test database.** Real engine, but tests become order-dependent and the environment is not reproducible on a clean checkout. Rejected.

## Consequences

- Integration tests catch PostgreSQL-specific defects, such as `unaccent` being applied to the column but not to the search term.
- Docker is required to run the integration layer, locally and in CI. GitHub-hosted Linux runners provide it.
- Container start-up adds seconds per test run; reusing one container and Spring test context per test run keeps the PR suite fast.
- Testcontainers configuration is commented in the code and links to this ADR.
