# Task 04: Local PostgreSQL and Flyway baseline

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** Run PostgreSQL locally with Docker Compose and manage the schema with Flyway from the first migration, so local, CI and production databases are built the same way.

**Acceptance criteria:**
- [ ] `docker-compose.yml` with a `postgres` service (pinned version matching Neon's major version), named volume and healthcheck; credentials from `.env` (ignored), with `.env.example` committed as the template. Compose only reads `.env`, so the local setup step (`cp .env.example .env`) is documented in the README and in `CLAUDE.md` "Commands", and CI creates `.env` the same way (Task 10). The example holds throwaway local credentials, never real secrets.
- [ ] Flyway configured in `app`; `V1__baseline.sql` enables the `unaccent` extension (used by search in Task 20; available on Neon). Migration numbers are reserved in the cards: V2–V3 Task 16, V4 Task 21.
- [ ] The app starts against the Compose database and Flyway reports the migration applied.

**Verification:**
- [ ] `docker compose up -d postgres` → container healthy.
- [ ] `./gradlew :app:bootRun` → log shows Flyway migration and `/actuator/health` returns `UP`.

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
