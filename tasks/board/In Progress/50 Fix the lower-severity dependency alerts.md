# Task 50: Fix the lower-severity dependency alerts

**Priority:** LOW

[tag:phase-1] [tag:security] [tag:S]

**Description:** Since Task 49 GitHub knows the Gradle dependencies, and Dependabot reported three vulnerabilities on 2026-12-23. All are rated below high, so the pull request scan does not block on them, and all are in development dependencies, not in the shop:

| Alert | Severity | Library | Fixed in |
|---|---|---|---|
| 1 | Medium | `org.apache.commons:commons-lang3` | 3.18.0 |
| 2 | Low | `org.mozilla:rhino` | 1.7.14.1 |
| 3 | Medium | `org.apache.commons:commons-configuration2` | 2.15.0 |

**Acceptance criteria:**
- [ ] For each alert the card says which tool brings the library, and whether the project can be affected.
- [ ] Each library is raised to a fixed version with a security floor (`gradle/libs.versions.toml`, as in Task 34), or by updating the tool that brings it. A floor that breaks the tool is not kept: the alert is then reported to the owner with the reason, never dismissed.
- [ ] Nothing is added to an ignore list, and no test or threshold changes.

**Verification:**
- [ ] The dependency scan of the pull request lists none of the three.
- [ ] `./gradlew build`, `contractTest`, `:app:pitest` and the API tests pass.
- [ ] After the merge, the three alerts are closed as fixed.

**Dependencies:** 34, 49

**Parent:** None

**Children:** None

**Files likely touched:**
- `gradle/libs.versions.toml`
- `build.gradle.kts`, `app/build.gradle.kts`, `api-tests/build.gradle.kts`

**Estimated scope:** Small
