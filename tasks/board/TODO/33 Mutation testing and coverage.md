# Task 33: Mutation testing and coverage

**Priority:** MEDIUM

[tag:phase-1] [tag:quality] [tag:S]

**Description:** PIT (Gradle plugin `info.solidsoft.pitest`) on `domain` and `service` and JaCoCo coverage, with thresholds from `CONSTRAINTS.md`, explained in comments and in the strategy doc.

**Acceptance criteria:**
- [ ] PIT limited to `domain` and `service`, running unit tests only (`targetTests` excludes the Spring and Testcontainers tests, which would start a context and a container for every mutation run); comments explain what a mutant is, why that scope, why only unit tests, and how to read the report.
- [ ] JaCoCo HTML/XML reports; thresholds enforced as agreed in Task 13.
- [ ] Mutation testing section of `docs/test-strategy.md` completed.

**Verification:**
- [ ] `./gradlew :app:pitest` runs and meets the threshold.
- [ ] `./gradlew :app:jacocoTestReport` produces the report.

**Dependencies:** 13, 21, C4

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/build.gradle.kts`
- `gradle/libs.versions.toml`
- `docs/test-strategy.md`

**Estimated scope:** Small
