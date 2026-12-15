# Task 08: Container image and full Compose stack

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** Multi-stage Dockerfile for the app and an `app` service in Docker Compose, so local runs, CI end-to-end jobs and the Render deployment all use the same image.

**Acceptance criteria:**
- [ ] Multi-stage `Dockerfile` (build with Gradle, run on a slim JRE of the project's Java version), non-root user, JVM flags tuned for low RAM (`-XX:MaxRAMPercentage`).
- [ ] A way to build the image from a jar Gradle already built (e.g. a separate runtime target or build argument), so CI does not compile everything twice; documented in a Dockerfile comment.
- [ ] Compose `app` service depends on a healthy `postgres`; healthcheck on `/actuator/health`.
- [ ] `.dockerignore` keeps `node_modules`, build output and secrets out of the context.

**Verification:**
- [ ] With a `.env` copied from `.env.example`: `docker compose up --build -d` → both services healthy.
- [ ] `curl localhost:8080/actuator/health` → `UP`; `curl localhost:8080/` → frontend HTML.

**Dependencies:** 04, 07

**Parent:** None

**Children:** None

**Files likely touched:**
- `Dockerfile`
- `.dockerignore`
- `docker-compose.yml`

**Estimated scope:** Small
