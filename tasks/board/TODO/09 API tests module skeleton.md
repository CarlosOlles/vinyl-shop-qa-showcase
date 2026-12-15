# Task 09: API tests module skeleton

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** REST Assured + JUnit 5 project in `api-tests/` that runs against an already running app (Compose locally and in CI, the public URL after deploy), with tags to split smoke and regression.

**Acceptance criteria:**
- [ ] Base URL taken from a system property / env var (default `http://localhost:8080`).
- [ ] One `@Tag("smoke")` test checks `/actuator/health`; class header follows the documentation standard.
- [ ] Dedicated Gradle tasks `apiSmokeTest` and `apiRegressionTest`; the default `test` task of this module runs nothing, so plain `./gradlew build` never needs a running app.
- [ ] `CLAUDE.md` "Commands" lists both tasks and the Compose command they need.

**Verification:**
- [ ] With the Compose stack up: `./gradlew :api-tests:apiSmokeTest` passes.
- [ ] With the stack down, `./gradlew build` passes and does not try to run them.

**Dependencies:** 02, 08

**Parent:** None

**Children:** None

**Files likely touched:**
- `api-tests/build.gradle.kts`
- `api-tests/src/test/java/.../HealthSmokeTest.java`
- `api-tests/src/test/java/.../support/ApiConfig.java`
- `CLAUDE.md`

**Estimated scope:** Small
