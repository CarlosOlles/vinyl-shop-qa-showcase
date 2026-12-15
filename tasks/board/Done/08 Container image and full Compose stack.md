# Task 08: Container image and full Compose stack

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** Multi-stage Dockerfile for the app and an `app` service in Docker Compose, so local runs, CI end-to-end jobs and the Render deployment all use the same image.

**Acceptance criteria:**
- [x] Multi-stage `Dockerfile` (build with Gradle, run on a slim JRE of the project's Java version), non-root user, JVM flags tuned for low RAM (`-XX:MaxRAMPercentage`).
- [x] A way to build the image from a jar Gradle already built (e.g. a separate runtime target or build argument), so CI does not compile everything twice; documented in a Dockerfile comment.
- [x] Compose `app` service depends on a healthy `postgres`; healthcheck on `/actuator/health`.
- [x] `.dockerignore` keeps `node_modules`, build output and secrets out of the context.

**Verification:**
- [x] With a `.env` copied from `.env.example`: `docker compose up --build -d` → both services healthy.
- [x] `curl localhost:8080/actuator/health` → `UP`; `curl localhost:8080/` → frontend HTML.

**Dependencies:** 04, 07

**Parent:** None

**Children:** None

**Files likely touched:**
- `Dockerfile`
- `.dockerignore`
- `docker-compose.yml`

**Estimated scope:** Small

## Handoff (round 1, implementation worker)

**Summary:** Multi-stage `Dockerfile` (Temurin 25.0.5.1_2 JDK on Ubuntu noble builds `:app:bootJar` with Gradle cache mounts; Spring Boot `jarmode=tools extract --layers`; runtime on Temurin 25.0.5.1_2 JRE Alpine as non-root `app`, `JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -XX:MaxMetaspaceSize=128m -Xss512k"`). Build argument `JAR_SOURCE=source|prebuilt` selects the jar stage (`FROM jar-${JAR_SOURCE}`); with `prebuilt` the jar from `app/build/libs/` is copied and the Gradle stage is skipped by BuildKit (documented in the Dockerfile header). Compose `app` service: built from the Dockerfile (`JAR_SOURCE` passed through), `depends_on` postgres `service_healthy`, `DB_URL` set to the Compose network host `postgres`, no Spring profile (production defaults), host port `APP_PORT` (default 8080), 512 MB memory limit mirroring Render free, healthcheck `wget` on `/actuator/health` (5 s interval, 60 s start period). `.dockerignore` excludes `.env*`, keys, `.git`, `node_modules`, `.gradle`, build output (re-including `app/build/libs/`), docs, tasks, Markdown.

**Files changed:** `Dockerfile` (new), `.dockerignore` (new), `docker-compose.yml`, `.env.example` (optional `APP_PORT`), `app/README.md`, `README.md`, `CLAUDE.md` (Commands), this card.

**Tests and evidence (2026-12-15, Docker 29.10.2, run under project name `vinyl-shop-08` so the pre-existing `vinyl-shop_postgres-data` volume was never touched):**
- `cp .env.example .env && docker compose -p vinyl-shop-08 up --build -d --wait`: exit 0 in 1m24s (Gradle `:app:frontendBuild` + `:app:bootJar` BUILD SUCCESSFUL inside the image build); `ps`: app `Up (healthy)`, postgres `Up (healthy)`.
- `curl localhost:8080/actuator/health` → `{"groups":["liveness","readiness"],"status":"UP"}`; `curl localhost:8080/` → `<!doctype html>...` frontend; `/record.html` and `/cart.html` 200 text/html; `/v3/api-docs` 200 application/json.
- In the container: `id` → `uid=100(app)`; `MaxHeapSize=402653184` (384 MB = 75% of 512 MB), `UseSerialGC=true`; idle memory 214.5 MiB / 512 MiB; logs show Flyway applied V1 against `postgres:5432/vinyl_shop`.
- Prebuilt path: copied the jar out of the `jar-source` stage into `app/build/libs/`, then `docker build --build-arg JAR_SOURCE=prebuilt`: succeeded, the build log shows only `jar-prebuilt`, `extract` and runtime stages (no Gradle stage). This also proves the `.dockerignore` re-include of `app/build/libs/` works.
- Build context check (busybox `COPY . /ctx` + `find`): no `.env`, `.git`, `node_modules`, `docs`, `tasks` in the context.
- `JAR_SOURCE=prebuilt docker compose config` → `args: JAR_SOURCE: prebuilt`; default → `source`.
- Gradle/npm test suites not run: no Java or frontend source changed, and no JDK 25 is installed on the host (the in-image Gradle build compiled the app successfully).
- Cleanup done: `docker compose -p vinyl-shop-08 down -v`, removed the built images and the Temurin/busybox images pulled for the test, deleted `.env` and `app/build`.

**Skills used:** source-driven-development (Spring Boot Dockerfiles/efficient-images docs checked; Temurin tags verified by pulling).

**Decisions:**
- No ADR: the single-image idea is already ADR 0003; the build-argument choice is documented in the Dockerfile header and app/README.
- Builder on Ubuntu (glibc) because the Gradle Node plugin downloads the glibc Node binary; runtime on Alpine (smallest, ships busybox `wget` for the healthcheck).
- Container runs with no Spring profile, like production; `.env`'s `DB_URL` (localhost, for bootRun) is deliberately not passed to the container.
- AOT cache / CDS training run not added: it needs a database at image build time; candidate for the deployment phase if cold start matters.

**Documentation:** app/README (new "Container image" section; JVM memory section now marked applied with the measured heap/RSS; env table gains `APP_PORT`, `JAR_SOURCE`, `JAVA_TOOL_OPTIONS`; Endpoints table lists `/`, `/record.html`, `/cart.html` per the Task 07 review); README "Running it locally"; CLAUDE.md Commands.

**Remaining issues:** none. Note for reviewers: verifying with the default project name and `down -v` would delete the owner's existing `vinyl-shop_postgres-data` volume; use `-p <other-name>`.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/19

## Review (round 1, independent reviewer): APPROVED

**Scope reviewed:** PR #19 (`feat/08-container-image`): `Dockerfile`, `.dockerignore`, `docker-compose.yml`, `.env.example`, `app/README.md`, `README.md`, `CLAUDE.md` (Commands), this card. No files outside the owned paths changed (`git diff --name-only main...HEAD`).

**Acceptance criteria**
- Multi-stage Dockerfile: Gradle `:app:bootJar` on Temurin 25.0.5.1_2 JDK (noble), layered extraction, runtime on the matching Temurin 25 JRE Alpine, non-root `app` (verified `uid=100(app)`), `JAVA_TOOL_OPTIONS` with `MaxRAMPercentage=75` (verified `MaxHeapSize=402653184`, `UseSerialGC=true` under the 512 MB limit). Met.
- Prebuilt-jar path: `JAR_SOURCE=prebuilt` selects `FROM jar-${JAR_SOURCE}`; documented in the Dockerfile header and app/README. Verified: the build ran only `jar-prebuilt`, `extract` and runtime stages. Met.
- Compose `app` depends on `postgres` `service_healthy`, healthcheck `wget` on `/actuator/health`. Met.
- `.dockerignore` excludes `.env*`, keys, `.git`, `node_modules`, build output (re-includes `app/build/libs/`), docs/tasks. Met.

**Verification run by the reviewer (2026-12-15, Docker 29.10.2, project `-p vinyl-shop-08r`; the owner's `vinyl-shop_postgres-data` volume was not touched)**
- `./gradlew build` (host JDK Temurin 25.0.5.1): BUILD SUCCESSFUL, 16/16 tests, 0 failures/skips (incl. `PostgresImageInSyncTest`, which still matches the Compose postgres image).
- `npm --prefix frontend test`: 3/3 passed.
- Fresh `.env` from `.env.example`, `docker compose -p vinyl-shop-08r up --build -d --wait`: exit 0; in-image `./gradlew :app:bootJar` BUILD SUCCESSFUL; app and postgres both `healthy`.
- `curl /actuator/health` → `{"groups":["liveness","readiness"],"status":"UP"}`; `/` → 200 `text/html` `<!doctype html>`; `/record.html`, `/cart.html`, `/v3/api-docs` 200; `/actuator/env`, `/actuator/info` 404 (not exposed). Flyway ran against `postgres:5432/vinyl_shop` (PostgreSQL 18.7); started in 4.7 s; idle memory 223 MiB / 512 MiB.
- Cleanup: `down`, removed the review volume and images, deleted `.env`.

**Five-axis notes**
- Correctness and security: no blocking issues. No secrets in the diff; `.env` never reaches the build context; container runs non-root with production defaults (no profile) and only `/actuator/health` exposed.
- Docs: app/README "Container image" section, env table (`APP_PORT`, `JAR_SOURCE`, `JAVA_TOOL_OPTIONS`), Endpoints table, JVM memory section (now "applied", measured figures), README and CLAUDE.md Commands are accurate against what I ran. No-ADR rationale holds (ADR 0003 covers the single image; the build-arg choice is a local mechanism documented in place).

**Non-blocking findings**
- Nit: in `JAR_SOURCE=source`, `COPY app/ app/` also copies a host `app/build/libs/*.jar` if one exists (the re-include in `.dockerignore`). Harmless because `bootJar` overwrites `app.jar`, but it invalidates the source layer cache whenever the host jar changes. Could be avoided later with a dedicated context or `COPY --exclude` once the Dockerfile frontend supports it stably.
- FYI: the healthcheck lives in Compose, not as a Dockerfile `HEALTHCHECK`; that is fine because Render uses its own health check path (configure `/actuator/health` there in the deployment task).
- FYI: the measured idle memory differs slightly from the worker's (223 vs 215 MiB); both well under the limit.

**Verdict:** APPROVED.
