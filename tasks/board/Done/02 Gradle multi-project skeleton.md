# Task 02: Gradle multi-project skeleton

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** Create the Gradle (Kotlin DSL) build with the `app` and `api-tests` subprojects, the wrapper, a version catalog and a Java toolchain, so that every module shares one build and one set of dependency versions (decision D2).

**Acceptance criteria:**
- [x] `settings.gradle.kts` includes `app` and `api-tests`; Gradle wrapper committed.
- [x] `gradle/libs.versions.toml` holds every dependency and plugin version (verified against official docs at implementation time).
- [x] Java 25 LTS (D7): toolchain configured for Java 25, and every plugin and library version in the catalog checked against official docs for Java 25 support.
- [x] Compatibility check for the whole Phase 1 toolchain, not only what this task uses: Spring Boot, springdoc, Testcontainers, Flyway, pact-jvm (JUnit 5 + Spring), Pact JS, openapi-diff, the REST Assured OpenAPI validator, PIT, JaCoCo and Allure are checked against Java 25 and the chosen Spring Boot version, and the OpenAPI version springdoc generates (3.0 or 3.1) is checked against what openapi-diff and the validator support. Versions for later tasks go into the catalog now and the findings go into the PR description. Any incompatibility stops the task with a `NEEDS-OWNER` question, because it would reopen D7.
- [x] Build files carry comments explaining the *why* of non-obvious settings.
- [x] `CLAUDE.md` "Commands" lists the build commands.

**Verification:**
- [x] Build succeeds: `./gradlew build`
- [x] `./gradlew projects` lists `:app` and `:api-tests`.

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

---

## Handoff (round 1, 2026-12-15)

**Summary.** Gradle 9.9.4 (Kotlin DSL) build with the `app` and `api-tests` subprojects, the wrapper (distribution pinned by SHA-256), a version catalog with the whole Phase 1 JVM toolchain, and a Java 25 toolchain in both modules. The foojay resolver plugin lets Gradle download JDK 25 when the machine has none. Both modules are plain `java` modules for now: Task 03 applies the Spring Boot plugin in `app`, and Task 09 adds the REST Assured suite in `api-tests`.

**Files changed.**
- `settings.gradle.kts`: plugin repositories, foojay resolver, central repositories (`FAIL_ON_PROJECT_REPOS`), `include("app", "api-tests")`.
- `build.gradle.kts`: declares every plugin once with `apply false`, so they all resolve from the catalog into one classloader.
- `app/build.gradle.kts` and `api-tests/build.gradle.kts`: `java` plugin, Java 25 toolchain from `libs.versions.java`, JUnit Platform.
- `gradle/libs.versions.toml`: every version, each with a comment saying what was checked.
- `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`: wrapper for Gradle 9.9.4. The jar's SHA-256 matches the official `621008af…cdaf8`, and `distributionSha256Sum` is set.
- `CLAUDE.md`: Commands section.
- This card.

**Tests and results.** Run on Eclipse Temurin 25.0.5.1+2. Neither Java nor Gradle is installed on this machine, so a verified portable JDK and Gradle were used from the session scratchpad.
- `./gradlew build`: BUILD SUCCESSFUL, and `--warning-mode all` shows no deprecation warnings. The build has no sources yet, so the test tasks report NO-SOURCE.
- `./gradlew projects`: lists `:api-tests` and `:app`.
- `./gradlew javaToolchains`: Temurin JDK 25 detected, and auto-download is enabled.
- Throwaway smoke project in the scratchpad (not committed): Java 25 toolchain on Gradle 9.9.4 with JUnit 6.1.3, REST Assured 7.0.0 + json-path-gpath, the Atlassian `OpenApiValidationFilter` 3.0.0 against a JDK HttpServer, openapi-diff-core 2.1.7, PIT 1.31.0 through gradle-pitest-plugin 1.19.0 with pitest-junit5-plugin 1.2.3, JaCoCo 0.8.16, and the Allure Gradle plugin 4.3.1 with Allure Java 3.2.0 and the Allure 3 report.
  - Results: 3/3 tests passed. The validator accepted a valid response and rejected one breaking the schema. openapi-diff flagged a string→number change as incompatible. PIT killed 3/3 mutants. The JaCoCo HTML report and the Allure report were both produced.

**Compatibility findings** (the details are also in the PR description). No incompatibility with Java 25, so D7 stands.
- Gradle 9.9.4: runs on JVM 17 to 27, and Java 25 is supported since 9.1.0.
- Spring Boot 4.2.0: Java 17 to 27, Gradle 8.14+/9.x, Spring Framework 7.1. It manages Flyway 12.11.0, Testcontainers 2.0.5, JUnit 6.1.3, AssertJ 3.27.7 and PostgreSQL 42.7.14. It no longer manages REST Assured.
- springdoc 3.3.0: the line for Boot 4, built on Boot 4.2.0. **Its default output is OpenAPI 3.1.**
- openapi-diff 2.1.7: **OpenAPI 3.0 only.** OpenAPI 3.1 support is still open upstream (OpenAPITools/openapi-diff#947). The Atlassian validator also targets 3.0. Task 23 must therefore set `springdoc.api-docs.version=openapi_3_0`. That is a configuration choice, not a toolchain conflict.
- Atlassian validator 3.0.0: moved to `com.atlassian.oai:openapi-request-validator-*` (the old `swagger-request-validator-*` artifacts are relocation POMs). It needs Java 21+ and was built against REST Assured 5.5.7, but it works with REST Assured 7.0.0 (smoke test).
- REST Assured 7.0.0: uses the JDK HttpClient. JSON paths need `json-path-gpath`. Jackson 3 is preferred when both are on the classpath.
- pact-jvm 4.7.7: JDK 17+, tested up to 27. Use `au.com.dius.pact.provider:spring7` for Boot 4. It is built on JUnit 5.14 and Spring 7.0.10, and the Boot BOM lifts it to JUnit 6.1.3 and Spring 7.1. Task 29 has to confirm that in a real provider run (residual risk, not verified here).
- Pact JS 17.1.4: Node ≥ 22. The version belongs in `frontend/package.json` (Tasks 06/28), not in the Gradle catalog.
- PIT: 1.31.0 needs a Java 17+ runtime and uses ASM 9.11. gradle-pitest-plugin 1.19.0 is the first stable release for Gradle 9. pitest-junit5-plugin 1.2.3 works with JUnit 6.1.3 in the smoke test, although official JUnit 6 support is still open (pitest/pitest-junit5-plugin#113). With Spring dependency management there is a known launcher-dependency issue (szpak/gradle-pitest-plugin#391), and its workaround is `addJUnitPlatformLauncher = false`. Both are notes for Task 33.
- JaCoCo 0.8.16: official support for Java 25 since 0.8.14, and for Java 27 since 0.8.16.
- Allure: allure-junit-platform 3.2.0 is built on JUnit 6.1 and needs a Java 17+ test JVM. Allure Gradle 4.3.1 uses the Allure 3 report runtime (npm) by default. Its `downloadAllure` task triggers a Gradle 10 deprecation ("Task.project at execution time") and is not configuration-cache compatible. The npm install also reports audit warnings. Both are notes for Task 36.

**Skills used.** source-driven-development: versions were checked against the official docs, Maven Central and Gradle Plugin Portal metadata, and the upstream issue trackers.

**Decisions.**
- `io.spring.dependency-management` (1.1.7, the version Boot's plugin uses) is pinned for Task 03 instead of Gradle's native `platform()`. It allows property-based version overrides, and gradle-pitest-plugin integrates with it. Final choice: Task 03.
- Libraries whose versions Spring Boot manages are not given versions in the catalog. The Boot BOM stays the single source for them. `api-tests` does not import the Boot BOM, so `junit` and `assertj` are pinned equal to Boot's managed versions.
- Java toolchain is set per module (3 lines each) instead of a `subprojects {}` block or a `build-logic` convention plugin. This avoids cross-project configuration while there are only two modules.
- The foojay plugin version is the only version outside the catalog, because settings plugins resolve before the catalog exists. The reason is commented in `settings.gradle.kts`.

**Documentation.** `CLAUDE.md` Commands now lists the build commands. README and `docs/` were not touched because they are outside this task's owned paths. A "Running it locally" note in the README (JDK 17+ needed to start Gradle) may be worth adding in a later task.

**Remaining issues.** None blocking. The residual risks for Tasks 23, 29, 33 and 36 are listed above. This machine has no JDK installed, so the owner needs JDK 17+ (25 recommended) locally to run `./gradlew`.

**PR.** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/4

---

## Review (round 1, 2026-12-15): APPROVED

**Scope reviewed.** `settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `api-tests/build.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/*`, `gradlew`, `gradlew.bat`, the `CLAUDE.md` Commands section, this card and the PR #4 description. `git diff --name-only main...HEAD` lists only owned paths.

**Verification run by the reviewer** (portable Eclipse Temurin 25.0.5.1+2 from the session scratchpad, `JAVA_HOME` set for these commands only):
- `./gradlew build --warning-mode all`: BUILD SUCCESSFUL, no deprecation warnings (all test tasks NO-SOURCE, as expected for an empty skeleton).
- `./gradlew projects`: lists `:api-tests` and `:app`.
- `./gradlew javaToolchains`: Temurin JDK 25 detected, auto-download enabled.
- Wrapper jar SHA-256 `621008af…cdaf8` equals the official `https://services.gradle.org/distributions/gradle-9.9.4-wrapper.jar.sha256`; `distributionSha256Sum` equals the official `gradle-9.9.4-bin.zip.sha256`. `gradlew` is committed with mode 100755, `gradlew.bat` with CRLF.
- All five plugins in the catalog resolved during the build. The library coordinates and versions in the catalog (springdoc 3.3.0, pact `junit5`/`spring7` 4.7.7, openapi-diff-core 2.1.7, rest-assured and json-path-gpath 7.0.0, openapi-request-validator-restassured 3.0.0, junit-bom 6.1.3, allure-bom 3.2.0, assertj 3.27.7, pitest 1.31.0, pitest-junit5-plugin 1.2.3, jacoco 0.8.16) all exist on Maven Central.

**Acceptance criteria.** All met. The Java 25 compatibility findings are recorded in the PR description and the handoff; the OpenAPI 3.1 vs 3.0 gap is correctly treated as a configuration choice for Task 23 (`springdoc.api-docs.version=openapi_3_0`), not a D7 conflict. Build files explain the non-obvious settings (`apply false`, `FAIL_ON_PROJECT_REPOS`, foojay version outside the catalog, per-module toolchain).

**Documentation.** `CLAUDE.md` Commands lists the build commands and the JDK 17+ prerequisite accurately. Leaving README and `docs/` unchanged is justified (outside owned paths).

**Non-blocking notes.**
- The toolchain comments link to ADR 0006, which does not exist yet; Task 12 creates it (plan D7). Task 12 should keep that number.
- `junit-jupiter`, `junit-platform-launcher` and `allure-junit-platform` have no version and rely on a BOM; Task 09 must import `platform(libs.junit.bom)` and `platform(libs.allure.bom)` in `:api-tests`, which does not get the Spring Boot BOM.
- Residual risks for Tasks 23, 29, 33 and 36 (listed in the handoff) carry forward.
