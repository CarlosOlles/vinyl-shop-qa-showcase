# Task 58: Remove the deployment from the code comments

**Priority:** LOW

[tag:docs] [tag:XS]

**Description:** Found by Task 57. The shop will not be deployed (plan, D12), but some comments still say that Render runs the image or that Neon is the production database. Comments explain why something is the way it is, so they must give a reason that is still true.

**Acceptance criteria:**
- [x] No comment in the code, the build files, the `Dockerfile` or `docker-compose.yml` presents Render, Neon or a deployment as existing or planned. Where a value came from there (512 MB, PostgreSQL 18), the comment says so and why it stays.
- [x] Only comments change.
- [x] The scripts in `app/src/main/resources/db/migration/` do not change: Flyway refuses an applied migration whose content is different. The ADRs do not change either.

**Verification:**
- [x] A search for "Render", "Neon", "deploy" and "hosted" in the tracked files, outside the plan, the ADRs, the migrations and the board: every match says where a value came from, or is not about hosting the shop ("deployable", the `deploy:` key of Compose, GitHub Pages, "render" as a verb). The matches left are listed in the card.
- [x] `pr-gate` is green.

**Dependencies:** 57

**Parent:** None

**Children:** None

**Files likely touched:**
- `Dockerfile`, `docker-compose.yml`, `app/build.gradle.kts`, `app/src/main/resources/application.yml`, `app/src/main/java/**` (`CatalogueService` names "the hosted database")
- `api-tests/build.gradle.kts`, headers in `api-tests/src/test/java/**` and `app/src/test/java/**`
- `e2e/playwright.config.ts`

**Estimated scope:** XS

## Handoff (2026-12-23)

**Skills:** `documentation-and-adrs`.

**Done:** 16 files, comments only. Comments that named Render, Neon or a deployment now give the reason that still holds: 512 MB and PostgreSQL 18 came from the free hosting first planned, and stay so that a memory increase is noticed and because the migrations and tests are checked against that version. The catalogue order is still by id, because the collation can differ between PostgreSQL servers. Comments that said "production" for an environment that will not exist were changed too (`application.yml`, `docker-compose.yml`, `Dockerfile`, `frontend/vite.config.ts`, `ApplicationIntegrationTest`, `StaticFrontendTest`).

**Also corrected:** `application.yml` said that CI takes the database credentials from GitHub Secrets. CI copies `.env.example` to `.env` (`pr.yml`, `nightly.yml`, ADR 0007).

**Checks:**
- Every changed line outside the board is a comment line, and `docker compose config` gives the same output before and after.
- No file under `db/migration/` or `docs/adr/` changed.
- `npm run lint` passes in `e2e/` and `frontend/`. The Gradle suites run in `pr-gate`.

**Matches left** of the search for "Render", "Neon", "deploy" and "hosted" (outside the plan, the ADRs, the migrations and the board):
- Where a value came from, or that the shop is not hosted: `Dockerfile` (JVM memory), `docker-compose.yml` (PostgreSQL version, memory limit), `app/README.md` ("JVM memory"), `README.md` (status line).
- "deployable" or "deployed together" as one unit (ADR 0003): `Dockerfile`, `CLAUDE.md`, `app/README.md`, `app/build.gradle.kts`, `VinylShopApplication`, `StaticFrontendTest`, `docs/api-conventions.md`, `docs/test-strategy.md`.
- GitHub Pages: `.github/workflows/nightly.yml`. The `deploy:` key: `docker-compose.yml`.
- "render" as a verb, a form key or a class name: the issue templates, `FrontendPagesSmokeTest`, `StaticFrontendTest`, `OpenApiBaselineCheck`, `docs/api-conventions.md`, `frontend/src/api/client.ts`, `frontend/src/pages/catalogue.test.ts`.
- "neon" inside "LineOnly": `CartTest`, `docs/traceability.md`.

## Review (2026-12-23, round 1): APPROVED

Reviewed at `8195233`, up to date with `main`. **Skills:** `code-review-and-quality`, `documentation-and-adrs`.

**Checked independently:**
- Only comments change: every changed line outside the board starts with a comment marker, `Dockerfile` and `application.yml` are identical once comment lines are removed, and `docker compose config` gives the same output for the old and new file. No file under `db/migration/` or `docs/adr/` changes, and nothing outside the owned paths.
- The new reasons are true: 512 MB is the limit in Compose, which CI also starts, and matches `app/README.md` ("JVM memory"); the tests use the same PostgreSQL image as Compose; `pr.yml` and `nightly.yml` copy `.env.example` to `.env`, and neither takes database credentials from GitHub Secrets; the collation does differ between Alpine and Debian images.
- The search was repeated: no match presents Render, Neon or a deployment of the shop as existing or planned.

**Tests:** `:app:test` 358 of 358 passed, none skipped; `:api-tests:compileTestJava` compiles; lint passes in `e2e/` and `frontend/`. The API and Playwright smoke tests and the contract tests were not run locally; they passed in CI, and `pr-gate` is green on `8195233`. The merge waits for it to be green again on the commit with this report.

**Findings:** none blocking.
- **Nit:** the list of matches left in the handoff is not complete. It misses "render" inside other words or as a verb in `CONSTRAINTS.md`, `e2e/tests/navigation.spec.ts`, `frontend/src/layout/` and `frontend/src/pages/`. None is about hosting.
- **Nit (already there before this task):** `HealthSmokeTest` says it is the first check of the smoke suite, but nothing in `api-tests` sets the order of the test classes.
- **Nit (already there before this task):** a comment in `ApplicationSmokeTest` still says "a public instance". It explains a rule and does not say that one exists.
