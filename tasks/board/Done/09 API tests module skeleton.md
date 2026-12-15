# Task 09: API tests module skeleton

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** REST Assured + JUnit 5 project in `api-tests/` that runs against an already running app (Compose locally and in CI, the public URL after deploy), with tags to split smoke and regression.

**Acceptance criteria:**
- [x] Base URL taken from a system property / env var (default `http://localhost:8080`).
- [x] One `@Tag("smoke")` test checks `/actuator/health`; class header follows the documentation standard.
- [x] Dedicated Gradle tasks `apiSmokeTest` and `apiRegressionTest`; the default `test` task of this module runs nothing, so plain `./gradlew build` never needs a running app.
- [x] `CLAUDE.md` "Commands" lists both tasks and the Compose command they need.

**Verification:**
- [x] With the Compose stack up: `./gradlew :api-tests:apiSmokeTest` passes.
- [x] With the stack down, `./gradlew build` passes and does not try to run them.

**Dependencies:** 02, 08

**Parent:** None

**Children:** None

**Files likely touched:**
- `api-tests/build.gradle.kts`
- `api-tests/src/test/java/.../HealthSmokeTest.java`
- `api-tests/src/test/java/.../support/ApiConfig.java`
- `CLAUDE.md`

**Estimated scope:** Small

## Handoff (round 1, 2026-12-15)

**Summary.** `api-tests` is now a REST Assured 7 + JUnit 6 suite that runs only against an already running app. `ApiConfig` resolves the base URL (`-Dapi.baseUrl`, then `API_BASE_URL`, then `http://localhost:8080`), strips trailing slashes, rejects a non-http(s) URL with a message naming the setting, and gives a shared request spec that logs request and response only when an assertion fails. `HealthSmokeTest` (`@Tag("smoke")`, full header) asserts `GET /actuator/health` returns 200 with `status: UP`, which also proves the database is reachable (the datasource indicator turns the status DOWN/503). Two Gradle tasks run the `test` source set: `apiSmokeTest` (tag `smoke`) and `apiRegressionTest` (every test). The module's default `test` task is disabled, so `./gradlew build` compiles the suite but never runs it.

**Files changed.**
- `api-tests/build.gradle.kts`: JUnit BOM, JUnit Jupiter + launcher, REST Assured + json-path-gpath; `test` disabled; `apiSmokeTest` / `apiRegressionTest`; forwards `-Dapi.baseUrl` to the forked test JVM; tasks never up to date.
- `api-tests/src/test/java/io/github/carlosolles/vinylshop/apitests/support/ApiConfig.java` (new).
- `api-tests/src/test/java/io/github/carlosolles/vinylshop/apitests/HealthSmokeTest.java` (new).
- `CLAUDE.md` (Commands): new "API tests" block with both tasks, the Compose command they need, the base URL settings, and why `build` does not run them.
- `gradle/libs.versions.toml`: unchanged (all aliases already existed from Task 02).

**Tests and results** (Java 25.0.5.1 Temurin on PATH; Docker engine 29.10.2).
- Stack down: `./gradlew build` -> BUILD SUCCESSFUL; `:api-tests:compileTestJava` ran, `:api-tests:test SKIPPED`, no API test executed.
- Stack down: `./gradlew :api-tests:apiSmokeTest` -> fails with `ConnectException` (expected: proves the task really calls the app).
- Stack up (`docker compose -p vinyl-shop-09 up --build -d --wait`, both services healthy):
  - `./gradlew :api-tests:apiSmokeTest` -> BUILD SUCCESSFUL, 1/1 passed; run twice, executed both times (not up to date).
  - `./gradlew :api-tests:apiRegressionTest` -> BUILD SUCCESSFUL, tests=1 skipped=0 failures=0.
  - `-Dapi.baseUrl=http://127.0.0.1:8080/` -> passed (property honoured, trailing slash handled).
  - `API_BASE_URL=http://localhost:9` -> fails with `ConnectException` (env var honoured).
  - `-Dapi.baseUrl=localhost:8080` -> fails with `IllegalStateException` naming `-Dapi.baseUrl` / `API_BASE_URL`.
  - `-Dapi.baseUrl=http://localhost:8080/nope` -> 404 assertion failure; the JUnit XML contains the logged request URI and response (log-on-failure works).
- Stack stopped with `docker compose -p vinyl-shop-09 down -v` (only the task's own volume `vinyl-shop-09_postgres-data` removed; the owner's `vinyl-shop_postgres-data` untouched). The temporary `.env` copied from `.env.example` was deleted. Note: the build re-tagged the local image `vinyl-shop-app:local` from this branch (app code identical to `main`).

**Skills used.** source-driven-development (REST Assured 7 / JUnit platform tag filtering / Gradle `Test` task configuration checked against the 02 findings and the APIs compiled against), test-driven-development (negative runs to prove the smoke test can fail).

**Decisions.**
- `apiRegressionTest` runs every test, not a `regression` tag: a test with a forgotten tag still runs nightly, and smoke is part of the full regression. With only `smoke` tests today it also avoids Gradle 9 failing a task that discovers no tests.
- Default `test` disabled rather than moving the suite to a separate source set, to keep the conventional `src/test/java` layout the card names. This turns off a task, not a test (CONSTRAINTS F1): the same tests run through the two dedicated tasks.
- Allure BOM not imported yet (the 02 note asked for both BOMs): nothing in this module uses Allure until Task 36, and an unused platform import would be dead config. Task 36 adds `platform(libs.allure.bom)` with the adapter.
- `-Dapi.baseUrl` is forwarded via a `CommandLineArgumentProvider` because Gradle forks the test JVM without the build's system properties; the env var is inherited as is.
- No unit test for `ApiConfig`'s resolution order: it would itself only run through the API tasks; the manual runs above exercise every branch.

**Documentation.** `CLAUDE.md` Commands updated. No ADR needed (no new architectural decision). `docs/test-strategy.md` already describes the API E2E layer and the PR-smoke / nightly-full split; not touched (not owned).

**Remaining issues.** None. CI wiring of `apiSmokeTest` is Task 10/34's job; the post-deploy run against the public URL is Phase 2.

**PR.** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/20

## Review (round 1, 2026-12-15): APPROVED

**Scope checked.** `git diff main...HEAD` touches only `CLAUDE.md` (Commands), `api-tests/**` and this card; `gradle/libs.versions.toml` unchanged (all aliases came from Task 02). No secrets; `.env` used only temporarily and deleted.

**Acceptance criteria.** All four met. Base URL resolution (`-Dapi.baseUrl`, then `API_BASE_URL`, then `http://localhost:8080`) is in `ApiConfig`, with trailing-slash stripping and a fail-fast message for a non-http(s) URL. `HealthSmokeTest` is `@Tag("smoke")` and its header covers layer, risk, why this layer and real vs mocked (F7). `apiSmokeTest` / `apiRegressionTest` exist; module `test` is disabled; `CLAUDE.md` lists both tasks, the Compose command and the URL settings.

**Verification run by the reviewer** (Temurin 25.0.5.1, Docker 29.10.2, Compose project `vinyl-shop-09r`, torn down with `down -v`; owner volume `vinyl-shop_postgres-data` untouched).
- Stack down: `./gradlew build --rerun-tasks` -> BUILD SUCCESSFUL; `:api-tests:compileTestJava` ran, `:api-tests:test SKIPPED`; `:app:test` 16/16 passed, 0 skipped.
- Stack up: `./gradlew :api-tests:apiSmokeTest` -> passed 1/1.
- Tag selection (the dispatch's question), probed with a temporary untagged `ReviewProbeTest` (deleted afterwards): `apiSmokeTest` ran only `HealthSmokeTest` (1 result file); `apiRegressionTest` ran both (2 result files). So smoke filters by tag and regression runs everything, which matches test-strategy ("nightly: all API E2E") and ADR 0002. The earlier "1/1" for regression was simply because only one test exists.
- `-Dapi.baseUrl=http://127.0.0.1:8080/` passed (forwarded to the forked JVM, slash stripped); `-Dapi.baseUrl=localhost:8080` failed with `IllegalStateException`; `API_BASE_URL=http://localhost:9` failed with `ConnectException`.
- Risk claim checked: with the `postgres` container stopped, `apiSmokeTest` failed on `HTTP/1.1 503 Service Unavailable`, so the smoke test really catches an app that cannot reach its database.

**Design points.**
- Running every test in `apiRegressionTest` rather than a `regression` tag is sound: a forgotten tag cannot drop a test from the nightly, and it avoids Gradle 9 failing a task that discovers no tests.
- Deferring `platform(libs.allure.bom)` to Task 36 is sound: `allure-junit-platform` has no version in the catalog, so Task 36 cannot add the adapter without the BOM (resolution would fail loudly). The deferral is recorded in a comment in `api-tests/build.gradle.kts`.
- Disabling the `test` task is not a disabled test (F1): the same tests run through the two dedicated tasks, and `build` still compiles them.

**Findings.**
- FYI: `docs/test-strategy.md` says "REST Assured + JUnit 5"; the module uses JUnit 6.1.3 (Boot-managed version). Not owned here; worth a wording fix in a docs task.
- Optional: Task 36's card could mention importing the Allure BOM in `:api-tests`; not required, since the build would fail without it.

No blocking issues.
