# Task 58: Remove the deployment from the code comments

**Priority:** LOW

[tag:docs] [tag:XS]

**Description:** Found by Task 57. The shop will not be deployed (plan, D12), but some comments still say that Render runs the image or that Neon is the production database. Comments explain why something is the way it is, so they must give a reason that is still true.

**Acceptance criteria:**
- [ ] No comment in the code, the build files, the `Dockerfile` or `docker-compose.yml` presents Render, Neon or a deployment as existing or planned. Where a value came from there (512 MB, PostgreSQL 18), the comment says so and why it stays.
- [ ] Only comments change.
- [ ] The scripts in `app/src/main/resources/db/migration/` do not change: Flyway refuses an applied migration whose content is different. The ADRs do not change either.

**Verification:**
- [ ] A search for "Render", "Neon" and "deploy" in the tracked files finds only the plan, the ADRs, the migrations, the board and GitHub Pages.
- [ ] `pr-gate` is green.

**Dependencies:** 57

**Parent:** None

**Children:** None

**Files likely touched:**
- `Dockerfile`, `docker-compose.yml`, `app/build.gradle.kts`, `app/src/main/resources/application.yml`
- `api-tests/build.gradle.kts`, headers in `api-tests/src/test/java/**` and `app/src/test/java/**`
- `e2e/playwright.config.ts`

**Estimated scope:** XS
