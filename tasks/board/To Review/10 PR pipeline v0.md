# Task 10: PR pipeline v0

**Priority:** HIGH

[tag:phase-0] [tag:ci] [tag:M]

**Description:** First version of `.github/workflows/pr.yml`: build, frontend lint and tests, unit and integration tests (Testcontainers on the runner's Docker), and the API smoke against the Compose stack. It becomes the required check for merging.

**Acceptance criteria:**
- [ ] Triggered on pull requests to `main`; Gradle and npm caches; JDK and Node versions match the project.
- [ ] Steps: frontend lint (`npm run lint`) → `./gradlew build` → image built from that jar (no second compile, Task 08) → `.env` created from `.env.example` (Compose only reads `.env`; Task 04) → `docker compose up` → `apiSmokeTest` → `docker compose down`.
- [ ] A final job named `pr-gate` that needs every other job and fails if any of them failed or was cancelled. It is the only required check (Task 14b), so jobs can be added or renamed later (Task 34) without touching branch protection.
- [ ] Test reports uploaded as artifacts on failure.
- [ ] Every job and non-obvious step has a comment explaining what and why.

**Verification:**
- [ ] `actionlint` passes locally (or in CI).
- [ ] Manual check: this task's own PR runs the workflow green, and `pr-gate` shows as a check.

**Dependencies:** 05, 07, 09

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/pr.yml`

**Estimated scope:** Medium
