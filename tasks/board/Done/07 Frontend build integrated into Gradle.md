# Task 07: Frontend build integrated into Gradle

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** Gradle builds the frontend and packages it inside the Spring Boot jar, so one command produces the single deployable described in the plan (one service, no CORS).

**Acceptance criteria:**
- [x] Gradle runs `npm ci`, the frontend unit tests (`npm test`, not the Pact suite, which belongs to `contractTest` in Task 29) and `npm run build` (node-gradle plugin or equivalent, Node version from `.nvmrc`).
- [x] Built assets are copied into the jar's `static/` resources at build time (generated output, not committed to `src/`).
- [x] Spring Boot serves `/` (`index.html`), `/record.html` and `/cart.html` as plain static files; no SPA fallback is needed (D10, ADR 0005).

**Verification:**
- [x] Build succeeds: `./gradlew :app:bootJar`
- [x] `jar tf app/build/libs/*.jar | grep -E 'static/(index|record|cart).html'` finds the three files.
- [x] Manual check: `java -jar` + Compose DB → `http://localhost:8080/` and `http://localhost:8080/cart.html` show the frontend, also after a reload.

**Dependencies:** 03, 06, C1

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/build.gradle.kts`
- `gradle/libs.versions.toml`

**Estimated scope:** Small

---

## Handoff (round 1)

**Summary:** `:app` applies the node-gradle plugin (7.1.0, already pinned in the catalog). Gradle downloads the exact Node version from `frontend/.nvmrc` (now `24.24.0`, latest 24 LTS on 2026-12-15; the plugin needs x.y.z) into the root `.gradle/nodejs`, runs `npm ci` (`npmInstall`), `frontendTest` (`npm test` = Vitest `unit` project only, JUnit XML to `app/build/test-results/frontendTest/`; wired into `check`) and `frontendBuild` (`npm run build` → `frontend/dist`). `processResources` copies `frontendBuild`'s output into `static/`, so the jar, `bootRun` and the test classpath all serve the built frontend; nothing is written under `src/`. Spring Boot's default static handling serves `/` (welcome page → `index.html`), `/record.html`, `/cart.html`; no fallback (unknown path → 404). The plain jar is disabled so `app/build/libs/` holds only `app.jar`.

**Files changed:**
- `app/build.gradle.kts`: node plugin, `node {}` config, `frontendTest`, `frontendBuild`, `processResources` into `static/`, `jar` disabled.
- `settings.gradle.kts`: Node.js ivy repository declared centrally (required by `FAIL_ON_PROJECT_REPOS`; plugin `distBaseUrl = null`, per the plugin FAQ).
- `frontend/.nvmrc`: `24` → `24.24.0`.
- `app/src/test/java/io/github/carlosolles/vinylshop/StaticFrontendTest.java`: new MockMvc test (5 cases: `/` forwards to `index.html`, three pages served as HTML, built assets referenced instead of `/src/*.ts`, unknown path 404).
- `CLAUDE.md` (Commands), `docs/adr/0003-single-deployable.md` (implementation note: output goes to the build's `static/`, not `src/main/resources/static/` as the ADR text said).

**Tests and results:**
- `./gradlew clean build`: BUILD SUCCESSFUL. App JUnit: 16/16 passed, 0 skipped (ApplicationConfigTest 2, ApplicationIntegrationTest 4, ApplicationSmokeTest 4, StaticFrontendTest 5, PostgresImageInSyncTest 1). Frontend Vitest via Gradle: 3/3 passed.
- `./gradlew :app:bootJar`: success; `jar tf app/build/libs/*.jar | grep -E 'static/(index|record|cart).html'` lists all three.
- Negative check: a temporarily broken `frontend/src/api/http.ts` made `:app:frontendTest` fail the build (reverted).
- Re-run is incremental: `npmInstall`, `frontendTest`, `frontendBuild` are UP-TO-DATE when the frontend is unchanged.
- `npm --prefix frontend run lint`: clean.
- Manual check with `java -jar app/build/libs/app.jar` (local profile, `.env` from `.env.example`) + `docker compose up -d --wait postgres`: health UP with db; `/` 200 text/html (catalogue, `<script src="/assets/catalogue-*.js">`), `/index.html`, `/record.html?id=1`, `/cart.html` 200 text/html, repeated requests identical, the referenced asset 200 `text/javascript`, `/no-such.html` 404. Checked with curl, not in a browser; app and Compose stopped afterwards, `.env` removed.

**Skills used:** source-driven-development (node-gradle usage/FAQ docs, Spring Boot plain-jar docs), test-driven-development (static-serving test).

**Decisions:**
- Exact Node version in `.nvmrc` so it stays the single source for Gradle, nvm and `actions/setup-node` (Task 10/31); `engines` keeps `^24`.
- Frontend tests run in `check`/`build`, not in `bootJar` (same as the Java tests); `frontendBuild` `mustRunAfter` `frontendTest`.
- `:app:test` now depends on the frontend build through `processResources` (ADR 0003 consequence: Node toolchain is part of the app build; downloaded automatically).

**Documentation:** CLAUDE.md Commands (build includes frontend, `bootJar`, `frontendTest`/`frontendBuild`, `java -jar`, config-cache limitation, `.nvmrc` exact). ADR 0003 implementation note. `app/README.md` is not in my owned paths: its Endpoints table could list `/`, `/record.html`, `/cart.html` (follow-up for the reviewer/owner).

**Remaining issues:**
- `--configuration-cache` fails: node-gradle 7.1.0 (latest release) `nodeSetup` holds a `Project` reference on Gradle 9.9. The project does not enable configuration cache, so the build is unaffected; noted in CLAUDE.md.
- Browser-level check of reload is the owner's manual verification (curl only here).

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/18

---

## Review (round 1): APPROVED

**Reviewer verification (run independently in the worktree, Java 25 Temurin, Docker engine running):**
- `./gradlew clean build`: BUILD SUCCESSFUL. App JUnit 16/16 passed, 0 skipped (ApplicationConfigTest 2, ApplicationIntegrationTest 4, ApplicationSmokeTest 4, StaticFrontendTest 5, PostgresImageInSyncTest 1); `:app:frontendTest` (Vitest `unit` project) 3/3 passed, JUnit XML written to `app/build/test-results/frontendTest/`.
- `./gradlew :app:bootJar`: `app/build/libs/` holds only `app.jar`; `jar tf` lists `BOOT-INF/classes/static/{index,record,cart}.html` and the hashed `assets/*.js`.
- Mutation check: replacing `from(frontendBuild)` in `processResources` with an empty file collection made 4 of 5 `StaticFrontendTest` cases fail (the 404 case correctly stays green). Restored afterwards.
- Manual check: `docker compose up -d --wait postgres` + `java -jar app/build/libs/app.jar` (local profile, `.env` from `.env.example`): health UP with db; `/`, `/index.html`, `/record.html?id=1`, `/cart.html` (requested twice) 200 `text/html`; the referenced `/assets/catalogue-*.js` 200 `text/javascript`; `/no-such.html` 404. curl only, no browser. App, Compose and `.env` removed afterwards.

**Acceptance criteria:** all three met. Node version comes from `frontend/.nvmrc`; `npm ci`, `npm test` (not Pact) and `npm run build` run from Gradle; output reaches `static/` through `processResources` only, nothing is written under `src/`; static serving uses Spring Boot defaults, with no fallback.

**Points from the dispatch:**
- ADR 0003: an appended "Implementation note (Task 07)" section. The Accepted status, decision, alternatives and consequences are unchanged, so this is an amendment, not a rewrite. It corrects the one implementation detail (`static/` in the build output rather than `src/main/resources/static/`) in line with the task's "not committed to `src/`" criterion.
- `.nvmrc` `24` -> `24.24.0`: needed because node-gradle requires x.y.z. The version resolved and downloaded from nodejs.org during the build. `engines` keeps `^24.0.0`, so nvm, `actions/setup-node` and Gradle share one source. Reasoned in the build file and CLAUDE.md.
- Configuration cache: the incompatibility (node-gradle 7.1.0 `nodeSetup` on Gradle 9) is documented in CLAUDE.md Commands. The project does not enable configuration cache.

**Five axes:** correct, and the build comments explain why each setting is there. The Node ivy repository is declared centrally with a content filter, which fits `FAIL_ON_PROJECT_REPOS`. No new dependencies (the plugin was already in the catalog). No secrets. Incremental: the npm tasks are UP-TO-DATE when nothing in the frontend changed. No changes outside the owned paths.

**Non-blocking (Nit/FYI):**
- Nit: `app/README.md` Endpoints table does not list `/`, `/record.html`, `/cart.html` yet. It is outside this task's owned paths, so it is left for a follow-up (for example Task 08 or the next task that touches `app/README.md`).
- FYI: `frontendBuild` writes to `frontend/dist/` (git-ignored), so `./gradlew clean` does not remove it. Vite empties the folder on every build, so stale assets cannot leak into the jar.
- FYI: the ADR 0003 Decision paragraph still names `app/src/main/resources/static/`; the appended note supersedes it. A forward reference in that paragraph would help readers, but it is not required.
