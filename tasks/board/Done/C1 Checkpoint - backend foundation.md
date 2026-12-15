# Checkpoint C1: Backend foundation (after Tasks 01–05)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-0] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms the backend foundation works before the frontend is packaged into it. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Task 07 depends on it.

**Acceptance criteria:**
- [x] `./gradlew build` passes, including the Testcontainers integration test.
- [x] App runs locally against Compose PostgreSQL; `/actuator/health` is `UP`.
- [x] No secrets in the repository (history included).
- [x] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [x] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** 01, 02, 03, 04, 05

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS

---

## Owner sign-off

- **Owner:** Carlos Ollés
- **Date:** 2026-12-15
- **Decision:** checkpoint C1 signed off as is.
- **Follow-up tasks:** none.

(Answer relayed by the orchestrator and recorded by the worker.)

## Owner question (answered, see "Owner sign-off"; round 1, 2026-12-15)

**Context:** every automated check on this card was run fresh on 2026-12-15 in the worktree for branch `chore/C1-backend-foundation` (HEAD `10c2d56`, identical to `main`). All three checks passed; the evidence is below. The card cannot be completed without your sign-off (fourth acceptance criterion).

**Question:** do you sign off Checkpoint C1 (backend foundation, Tasks 01-05), so Task 07 can start?

**Options:**
1. **Sign off as is** (recommended). Reply with your name and date, plus "no follow-ups". The worker records it here and the card goes to review.
2. **Sign off with follow-ups.** Name them; each becomes a new TODO card (none was found necessary, see "Gaps" below).
3. **Do not sign off.** Say which check or evidence is insufficient; the card stays open and Task 07 stays blocked.

**Consequence:** Task 07 (frontend build integrated into Gradle) depends on this checkpoint and stays blocked until you answer.

## Evidence (produced in this run, 2026-12-15)

Environment: Windows 11, Temurin JDK 25.0.5.1 on `PATH`, Gradle 9.9.4 wrapper, Docker Engine 29.10.2.

### 1. `./gradlew build` passes, including the Testcontainers integration test

- Command: `./gradlew build --rerun-tasks --no-build-cache` (forced so nothing came from an earlier run's outputs or cache).
- Result: `BUILD SUCCESSFUL in 13s`, `8 actionable tasks: 8 executed`, exit code 0.
- Test results (`app/build/test-results/test/*.xml`): 11 tests, 0 failures, 0 errors, 0 skipped.
  - `ApplicationIntegrationTest` (Testcontainers, `postgres:18.7-alpine`, Testcontainers 2.0.5, real Docker container): 4/4 passed in 8.2 s: `healthReportsTheDatabaseUp`, `flywayAppliedTheBaselineMigration`, `unaccentExtensionIsInstalledAndWorks`, `runsOnThePinnedPostgresVersion`.
  - `ApplicationSmokeTest`: 4/4 (`healthEndpointReportsUp`, `onlyTheHealthEndpointIsExposed`, `openApiSpecIsServed`, `swaggerUiIsServed`).
  - `ApplicationConfigTest`: 2/2. `PostgresImageInSyncTest`: 1/1.
  - `:api-tests:test`: NO-SOURCE (expected; the module gets tests from Task 09).

### 2. App runs locally against Compose PostgreSQL; `/actuator/health` is `UP`

- `cp .env.example .env` (git-ignored: `git check-ignore -v .env` -> `.gitignore:3:.env`).
- `docker compose up -d --wait postgres` -> `vinyl-shop-postgres-1 postgres:18.7-alpine Up 5 seconds (healthy)`.
- `./gradlew :app:bootRun` log: profile `"local"` active; Flyway `Database: jdbc:postgresql://localhost:5432/vinyl_shop (PostgreSQL 18.7)`, `Migrating schema "public" to version "1 - baseline"`, `Successfully applied 1 migration ... now at version v1`; `Tomcat started on port 8080`; `Started VinylShopApplication in 4.084 seconds`.
- `curl http://localhost:8080/actuator/health` -> HTTP 200, `"status":"UP"`, with components `db` UP (PostgreSQL), `diskSpace`, `ping`, `livenessState`, `readinessState`, `ssl` all UP. (Details are shown because the `local` profile sets `show-details: always`; the default profile sets `never`.)
- `GET /v3/api-docs` -> 200; `GET /swagger-ui.html` (following the redirect) -> 200.
- In the Compose database: `select version()` -> `PostgreSQL 18.7 on x86_64-pc-linux-musl`; `flyway_schema_history` -> `1|1|baseline|t`; extensions `plpgsql 1.0`, `unaccent 1.1`.

### 3. No secrets in the repository (history included)

- Scope: every ref in the main clone (`git rev-list --all` = 38 commits: 36 non-merge, 2 merge), covering `main`, all local branches and all `origin/*` branches.
- Gitleaks v8.30.1, run as a throwaway container (`ghcr.io/gitleaks/gitleaks@sha256:c00b6bd0aeb3071cbcb79009cb16a60dd9e0a7c60e2be9ab65d25e6bc8abbb7f`, repo mounted read-only, nothing installed on the machine): `gitleaks git /repo --log-opts="--all" --redact` -> `34 commits scanned`, `~675.76 KB`, **`no leaks found`**.
  - The 2 non-merge commits not counted (`9180fdb`, `33a6d98`) are pure card renames with 0 changed lines (nothing to scan); merge commits introduce no content of their own.
- Supplementary checks:
  - Files ever added matching `.env*`, `*.pem`, `*.p12`, `*.jks`, `*.key`, `id_rsa`: only `.env.example` (throwaway local values, `DB_PASSWORD=local-dev-only`, by design per ADR 0007).
  - Added lines matching `password|secret|token|api key` followed by a literal value, excluding `${...}` placeholders: only documentation text (`DB_PASSWORD=wrong` experiment note, `DB_PASSWORD=...` examples). No real credential.
  - GitHub secret scanning: `gh api repos/CarlosOlles/vinyl-shop-qa-showcase/secret-scanning/alerts --jq length` -> `0` open alerts.

### Cleanup

`bootRun` process stopped (port 8080 free), `docker compose down -v` (container, volume `vinyl-shop_postgres-data` and network removed), `.env` deleted, gitleaks image removed. The Testcontainers containers were reaped by Ryuk. No Docker containers or `vinyl` volumes remain.

### Gaps found

None blocking. No new task proposals: the only related observation is that secret detection relies on GitHub push protection (CONSTRAINTS.md F6) rather than a CI gitleaks step; that is the documented decision, so no card is proposed unless you want one.

## Handoff (worker, round 1)

- **Files changed:** this card only (moved TODO -> In Progress -> To Review; evidence, owner question, owner sign-off and handoff added).
- **Tests run:** `./gradlew build --rerun-tasks --no-build-cache`: 11/11 passed, failures none. Manual checks as above.
- **Skills used:** none beyond the checkpoint procedure (verification only, no code).
- **Documentation:** no change needed; the checkpoint changes no capability, command or configuration.
- **Commit:** on `chore/C1-backend-foundation`, pushed.
- **PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/17

## Review (reviewer, round 1, 2026-12-15): APPROVED

**Scope:** checkpoint card only (PR #17). The branch diff against `main` touches only this card (lane moves and recorded evidence); no application code, docs or config changed, as a checkpoint requires.

**Checks:**
- **Owner sign-off recorded:** yes. "Owner sign-off" section names Carlos Ollés, 2026-12-15, "signed off as is", follow-ups none. Matches the sign-off the orchestrator relayed ("sign off C1", 2026-12-15). Fourth acceptance criterion satisfied.
- **Evidence is real (spot-check rerun):** `./gradlew build --rerun-tasks` in the worktree (Temurin JDK 25.0.5.1, Docker Engine 29.10.2): `BUILD SUCCESSFUL`, 8 tasks executed. JUnit XML (fresh timestamps 2026-12-15T21:24-21:25Z): `ApplicationConfigTest` 2/2, `ApplicationIntegrationTest` (Testcontainers) 4/4, `ApplicationSmokeTest` 4/4, `PostgresImageInSyncTest` 1/1; 11/11 passed, 0 failures, 0 errors, 0 skipped. Matches the worker's recorded counts and test names exactly.
- **Health/Compose and secrets evidence:** not rerun (a light spot-check was requested); the recorded evidence is specific and internally consistent (versions, Flyway output, pinned gitleaks digest, commit counts with the 2 unscanned rename-only commits explained). The branch adds no secrets: the diff is the card text only.
- **Documentation:** no change needed; the checkpoint changes no capability or command. Rationale verified.

**Findings:** none blocking.
- FYI: secret detection relies on GitHub push protection (CONSTRAINTS.md F6) rather than a CI gitleaks step; the worker correctly noted this as a documented decision, and the owner asked for no follow-up.

**Verdict:** APPROVED. Card moved In Review -> Done; PR squash-merged.
