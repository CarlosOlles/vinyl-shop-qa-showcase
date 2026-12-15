# ADR 0007: Database settings come only from DB_* environment variables

- **Status:** Accepted
- **Date:** 2026-12-15
- **Related:** plan section "Watch the Git history", Tasks 03, 04, 05, 08, 10, deployment phase

## Context

The app talks to PostgreSQL in four places: a developer machine (Docker Compose), CI (Compose or Testcontainers), automated tests (Testcontainers) and production (Neon, from Render). The repository is public from the first push, so no real credential may ever be committed, and the local throwaway credentials must not drift between the database container and the app that logs in to it.

Spring Boot's own names (`SPRING_DATASOURCE_URL`...) and the postgres image's names (`POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_DB`) differ, so without a decision each place would pick its own set and they would have to be kept in sync by hand.

## Decision

One set of variables describes the database everywhere: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (plus the local-only `DB_NAME` and `DB_PORT` for Compose).

- `application.yml` reads `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` with no fallback for the credentials; only the `local` profile has a default URL, which holds no secret. `ApplicationConfigTest` enforces this.
- `docker-compose.yml` maps the same variables onto the image's `POSTGRES_*` variables and refuses to start if a credential is missing.
- Locally the values live in a git-ignored `.env` created from the committed `.env.example` (`cp .env.example .env`). Compose reads it natively; `./gradlew :app:bootRun` reads the same file and activates the `local` profile (`app/build.gradle.kts`). A variable already set in the shell wins over `.env` in both.
- CI creates `.env` the same way (Task 10); production values are set in Render's environment from Neon's connection details; tests get theirs from Testcontainers (Task 05).

## Alternatives considered

- **Spring's own `SPRING_DATASOURCE_*` names.** Works without any mapping in `application.yml`, but ties the Compose file and CI to Spring's naming, and leaves nothing in `application.yml` for `ApplicationConfigTest` to check.
- **A Spring profile file with local credentials (`application-local.yml`).** Simple, but makes a password part of the packaged app configuration, where it would also be used if the profile were activated by mistake elsewhere, and it would have to be exempted from `ApplicationConfigTest`. `.env.example` also holds a throwaway password, but only as a template that is never loaded until copied to `.env`.
- **Spring Boot's Docker Compose support (`spring-boot-docker-compose`).** Starts Compose and wires the connection automatically on `bootRun`, but hides how the app is configured in production and adds a dependency only for local runs; the explicit variables are the same in every environment.
- **Exporting the variables by hand in each shell.** No build logic, but differs between Bash and PowerShell and is easy to forget, so the first run fails with a confusing "could not resolve placeholder" error.

## Consequences

- Each environment changes only where the values come from, never the names: `.env` locally and in CI, Render's environment in production.
- `.env.example` documents every variable, and must only ever hold throwaway local values.
- `bootRun` contains a small `.env` reader: plain `KEY=VALUE` lines and `#` comments only, no variable expansion. Anything more complex belongs in the shell.
- The Compose database user is a superuser in its own container only; production uses Neon's role, so migrations must not need superuser rights (e.g. `unaccent` is a trusted extension, `V1__baseline.sql`).
