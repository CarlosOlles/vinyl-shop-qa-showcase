# Task 04: Local PostgreSQL and Flyway baseline

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** Run PostgreSQL locally with Docker Compose and manage the schema with Flyway from the first migration, so local, CI and production databases are built the same way.

**Acceptance criteria:**
- [x] `docker-compose.yml` with a `postgres` service (pinned version matching Neon's major version), named volume and healthcheck; credentials from `.env` (ignored), with `.env.example` committed as the template. Compose only reads `.env`, so the local setup step (`cp .env.example .env`) is documented in the README and in `CLAUDE.md` "Commands", and CI creates `.env` the same way (Task 10). The example holds throwaway local credentials, never real secrets.
- [x] Flyway configured in `app`; `V1__baseline.sql` enables the `unaccent` extension (used by search in Task 20; available on Neon). Migration numbers are reserved in the cards: V2–V3 Task 16, V4 Task 21.
- [x] The app starts against the Compose database and Flyway reports the migration applied.

**Verification:**
- [x] `docker compose up -d postgres` → container healthy.
- [x] `./gradlew :app:bootRun` → log shows Flyway migration and `/actuator/health` returns `UP`.

**Dependencies:** 03

**Parent:** None

**Children:** None

**Files likely touched:**
- `docker-compose.yml`
- `.env.example`
- `README.md`, `CLAUDE.md`
- `app/src/main/resources/db/migration/V1__baseline.sql`
- `app/src/main/resources/application.yml`

**Estimated scope:** Small

## Handoff (round 1, worker)

**Branch:** `feat/04-postgres-flyway`. **PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/14

**Summary**
- `docker-compose.yml`: `postgres` service on `postgres:18.7-alpine` (Neon's default major for new projects is 18, checked 2026-12-15 on neon.com/docs/postgresql/postgres-version-policy; minor pinned too), named volume `postgres-data` mounted at `/var/lib/postgresql` (the 18+ image layout), `pg_isready` healthcheck. Credentials come from `.env` via `DB_USERNAME`/`DB_PASSWORD` (`:?` makes Compose fail with a "cp .env.example .env" hint if missing); optional `DB_NAME`, `DB_PORT`.
- `.env.example`: throwaway local values only; `.gitignore` already ignores `.env` and keeps `.env.example`.
- Flyway: `spring-boot-starter-flyway` + `flyway-database-postgresql` (both BOM-managed, added to the catalog without versions). `application.yml` states `spring.flyway.locations` and sets `validate-migration-naming: true` so a misnamed migration fails startup instead of being skipped silently.
- `V1__baseline.sql`: `CREATE EXTENSION IF NOT EXISTS unaccent;` with reserved numbers V2–V3 (Task 16) and V4 (Task 21) noted.
- `app/build.gradle.kts`: `bootRun` reads the root `.env` (simple `KEY=VALUE` parser; shell variables win) and defaults `SPRING_PROFILES_ACTIVE=local`, so `./gradlew :app:bootRun` works as the card's verification states. This resolves the task 03 note that bootRun did not load `.env`.
- New ADR 0007 (DB_* env-var contract) plus its row in `docs/adr/README.md`.

**Files changed:** `docker-compose.yml`, `.env.example`, `app/build.gradle.kts`, `app/src/main/resources/application.yml`, `app/src/main/resources/db/migration/V1__baseline.sql`, `app/src/test/java/io/github/carlosolles/vinylshop/ApplicationSmokeTest.java` (Javadoc only), `app/README.md`, `gradle/libs.versions.toml`, `README.md`, `CLAUDE.md` (Commands section only), `docs/adr/0007-database-settings-from-db-env-vars.md`, `docs/adr/README.md` (index row), this card.

**Tests and verification (all executed, Java 25.0.5.1, Docker 29.10.2)**
- `./gradlew build`: BUILD SUCCESSFUL; `:app:test` 6/6 passed (ApplicationConfigTest 2, ApplicationSmokeTest 4), 0 skipped. The smoke test still excludes DataSource/JPA; Flyway's auto-configuration backs off without a DataSource, so no exclusion change was needed.
- `cp .env.example .env && docker compose up -d --wait postgres`: container `vinyl-shop-postgres-1` reported `Up (healthy)` on `postgres:18.7-alpine`.
- `./gradlew :app:bootRun`: log shows profile `local`, `Database: jdbc:postgresql://localhost:5432/vinyl_shop (PostgreSQL 18.7)`, `Migrating schema "public" to version "1 - baseline"`, `Successfully applied 1 migration ... now at version v1`; `GET /actuator/health` returned `"status":"UP"` with `db` UP.
- psql check: `unaccent` 1.1 installed, `select unaccent('Camarón')` → `Camaron`, `flyway_schema_history` has version 1 success.
- Without `.env`, `docker compose config` fails with "required variable DB_PASSWORD is missing a value: set DB_PASSWORD in .env (cp .env.example .env)".
- Cleaned up afterwards: `docker compose down -v`, local `.env` removed, app stopped.

**Skills used:** source-driven-development (Neon versions/unaccent, Spring Boot 4.2 Flyway how-to and properties appendix, postgres image README checked via fetched docs), documentation-and-adrs.

**Decisions**
- Postgres 18 (Neon default) rather than 17; minor pinned for reproducibility.
- `bootRun` loads `.env` and defaults to the `local` profile (ADR 0007). Alternative was documenting manual exports per shell; rejected as error-prone on Windows.
- Did not add a migration test: Task 05 owns the first Testcontainers integration test, which will exercise V1; naming errors are now caught at startup by `validate-migration-naming`.
- Docker Desktop was not running at start; the worker launched it to run the verification.

**Documentation:** root README "Running it locally", `app/README.md` (running, env vars, migrations table), CLAUDE.md Commands, ADR 0007.

**Remaining issues / notes for later tasks**
- Task 10 (CI) must create `.env` with `cp .env.example .env` as documented.
- Compose project name is fixed (`vinyl-shop`), so all worktrees share one local database volume; intended (one local DB), but parallel tasks that run different migrations against it can conflict; `docker compose down -v` resets it.
- On Neon, `unaccent` relies on the default role (member of `neon_superuser`) and the extension being trusted; to be confirmed in the deployment phase.

## Review (round 1, reviewer): APPROVED

**Scope reviewed:** PR #14 (`feat/04-postgres-flyway` vs `main`): `docker-compose.yml`, `.env.example`, `app/build.gradle.kts`, `application.yml`, `V1__baseline.sql`, `ApplicationSmokeTest` (Javadoc), `app/README.md`, `README.md`, `CLAUDE.md` (Commands only), `gradle/libs.versions.toml`, ADR 0007 and its index row, this card. All changes are inside the owned paths; `CONSTRAINTS.md` and the CLAUDE.md Rules section are untouched.

**Verification (all executed by the reviewer, Java 25.0.5.1, Docker engine 29.10.2 already running)**
- `./gradlew build --rerun-tasks`: BUILD SUCCESSFUL; `:app:test` 6/6 passed (ApplicationConfigTest 2, ApplicationSmokeTest 4), 0 skipped.
- Without `.env`: `docker compose config` fails with "required variable DB_PASSWORD/DB_USERNAME is missing a value: set ... in .env (cp .env.example .env)".
- `cp .env.example .env && docker compose up -d --wait postgres`: `vinyl-shop-postgres-1` on `postgres:18.7-alpine`, `Up (healthy)`.
- `./gradlew :app:bootRun`: profile `local`, `Database: ... (PostgreSQL 18.7)`, `Migrating schema "public" to version "1 - baseline"`, `Successfully applied 1 migration ... now at version v1`; `GET /actuator/health` → `"status":"UP"`, `db` UP.
- psql: `unaccent` 1.1 installed, `unaccent('Camarón')` → `Camaron`.
- Experiment: a misnamed `V2_typo.sql` makes bootRun fail with "Invalid versioned migration name format" (file removed afterwards), so `validate-migration-naming` works as claimed.
- Experiment: `DB_PASSWORD=wrong ./gradlew :app:bootRun` fails with "password authentication failed", so a shell variable does win over `.env` as ADR 0007 states.
- Cleaned up: app stopped, `docker compose down -v`, local `.env` removed.

**Checks against decisions and official sources**
- D1-D11 say nothing about the Postgres version; plan section 1 names Neon as production. Neon's version policy (fetched 2026-12-15): "Postgres 18 is the default version for new projects", and Neon runs 18.7, so `postgres:18.7-alpine` matches the major and even the minor. The tag exists on Docker Hub.
- `unaccent`: listed for PG14-19 on Neon's extensions page; `contrib/unaccent/unaccent.control` on REL_18_STABLE has `trusted = true`, so the ADR/migration comment that it needs no superuser is correct.
- The postgres 18+ image volume path (`/var/lib/postgresql`) is correct for the 18 image layout.
- Secrets: `.env` is git-ignored (`.gitignore:3`), `!.env.example` kept; `.env.example` holds only throwaway values (`local-dev-only`); no credential in `application.yml` (still enforced by `ApplicationConfigTest`); nothing secret in the diff.
- ADR 0007 is well reasoned (alternatives, consequences) and indexed as Accepted. Docs (root README, app/README, CLAUDE.md Commands) describe the setup step, the commands and the limits accurately.

**Findings (none blocking)**
- Nit: the `bootRun` `.env` reader handles plain `KEY=VALUE` and double quotes only; Compose also accepts single quotes and ` # inline comments` on unquoted values, so a `.env` that Compose reads correctly could give the app a different value. The limit is documented in ADR 0007 Consequences; fine for now.
- Nit: one comment line in `V1__baseline.sql` ("(Neon's default role is not a real superuser). IF NOT EXISTS ...") is not wrapped like the rest.
- FYI: the fixed Compose project name means all worktrees share one database volume (noted in the handoff); parallel tasks with different migrations should `down -v` between runs.
- FYI: no migration test here by design; Task 05's Testcontainers context test must exercise V1 (and should assert the Flyway history), as the smoke-test Javadoc now says.

**Verdict:** APPROVED.
