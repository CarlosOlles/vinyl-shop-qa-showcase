# Task 02: Gradle multi-project skeleton

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** Create the Gradle (Kotlin DSL) build with the `app` and `api-tests` subprojects, the wrapper, a version catalog and a Java toolchain, so that every module shares one build and one set of dependency versions (decision D2).

**Acceptance criteria:**
- [ ] `settings.gradle.kts` includes `app` and `api-tests`; Gradle wrapper committed.
- [ ] `gradle/libs.versions.toml` holds every dependency and plugin version (verified against official docs at implementation time).
- [ ] Java 25 LTS (D7): toolchain configured for Java 25, and every plugin and library version in the catalog checked against official docs for Java 25 support.
- [ ] Compatibility check for the whole Phase 1 toolchain, not only what this task uses: Spring Boot, springdoc, Testcontainers, Flyway, pact-jvm (JUnit 5 + Spring), Pact JS, openapi-diff, the REST Assured OpenAPI validator, PIT, JaCoCo and Allure are checked against Java 25 and the chosen Spring Boot version, and the OpenAPI version springdoc generates (3.0 or 3.1) is checked against what openapi-diff and the validator support. Versions for later tasks go into the catalog now and the findings go into the PR description. Any incompatibility stops the task with a `NEEDS-OWNER` question, because it would reopen D7.
- [ ] Build files carry comments explaining the *why* of non-obvious settings.
- [ ] `CLAUDE.md` "Commands" lists the build commands.

**Verification:**
- [ ] Build succeeds: `./gradlew build`
- [ ] `./gradlew projects` lists `:app` and `:api-tests`.

**Dependencies:** 01, 14a

**Parent:** None

**Children:** None

**Files likely touched:**
- `settings.gradle.kts`
- `build.gradle.kts`
- `gradle/libs.versions.toml`
- `gradle/wrapper/*`, `gradlew`, `gradlew.bat`
- `CLAUDE.md`

**Estimated scope:** Small
