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
- [x] For each alert the card says which tool brings the library, and whether the project can be affected.
- [x] Each library is raised to a fixed version with a security floor (`gradle/libs.versions.toml`, as in Task 34), or by updating the tool that brings it. A floor that breaks the tool is not kept: the alert is then reported to the owner with the reason, never dismissed.
- [x] Nothing is added to an ignore list, and no test or threshold changes.

**Verification:**
- [x] The dependency scan of the pull request lists none of the three.
- [x] `./gradlew build`, `contractTest`, `:app:pitest` and the API tests pass.
- [ ] After the merge, the three alerts are closed as fixed.

**Dependencies:** 34, 49

**Parent:** None

**Children:** None

**Files likely touched:**
- `gradle/libs.versions.toml`
- `build.gradle.kts`, `app/build.gradle.kts`, `api-tests/build.gradle.kts`

**Estimated scope:** Small

## Handoff (round 1)

**Summary.** The three libraries are on fixed versions: one through an update of its tool, two through security floors. The dependency scan now reports nothing at any severity. The post-merge check stays open.

| Alert | Brought by | Can the project be affected? | Before | Now | How |
|---|---|---|---|---|---|
| 1 `commons-lang3` | Commons Compress 1.27.1, in the Spring Boot Gradle plugin (build only; the application already had 3.21.0) | No. The flaw is in `ClassUtils.getClass` with very long input; Commons Compress does not use that class. | 3.16.0 | 3.21.0 | Floor. 4.2.1 is the newest Spring Boot |
| 2 `rhino` | The JSON schema validator inside `openapi-diff` (`openApiCheck` only) | No. The flaw is in `toFixed()`; the validator uses Rhino only for regular expressions, and the input is our own spec. | 1.7.7.2 | 1.7.15.1 | Floor. `openapi-diff` 2.1.8 still brings the old one |
| 3 `commons-configuration2` | `openapi-diff` (`openApiCheck` only) | No. The flaw is in reading an untrusted YAML configuration file; `OpenApiBaselineCheck` passes none. | 2.13.0 | 2.15.1 | `openapi-diff` 2.1.7 to 2.1.8 |

**Files.** `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`, this card.

**Decisions**
- **Tool first, floor second**, the order in `docs/test-strategy.md`, "When it fails".
- **`openapi-diff` 2.1.8 is from 2026-12-21**, and it also fixes some comparison rules. If the reviewer prefers an older release, the alternative is 2.1.7 with a floor for `commons-configuration2` 2.15.1; that combination was not tested.
- **Floor versions the project already uses:** 3.21.0 is what Spring Boot manages, and 1.7.15.1 is what `openapi-request-validator` brings. The advisory lists 1.7.15 as vulnerable too, so "1.7.14.1 or later" would not be enough for Rhino.

**Checks run**
- The scan of `pr.yml`, run locally with the same image: 3 lower findings before, 0 after. The `dependency-scan` job of the pull request: "0 high or critical (these block), 0 lower".
- `./gradlew build contractTest :app:pitest --rerun-tasks`: passed. 549 tests, 0 failed, 0 skipped: 335 application, 14 provider contract, 14 consumer contract, 177 frontend, 8 OpenAPI comparison, 1 spec export. PIT: 70 of 78 mutants killed (90%).
- API tests against the Compose stack (own project `t50`, removed afterwards): regression 39 of 39, smoke 8 of 8.
- `openApiCheck` still finds a breaking change: with a path renamed in the baseline it failed with "BREAKING CHANGE"; with the file restored it passed.
- All checks of the pull request passed on the code commit.

**Skills used**
- `security-and-hardening`: each alert checked for whether the vulnerable code is reached, and for the smallest fix.
- `source-driven-development`: GitHub advisories, release notes of `openapi-diff`, Rhino and Commons, published POMs, Gradle's page on dependency constraints.
- Skipped `test-driven-development`: no code with behaviour changed; the scan before and after is the check. Skipped `debugging-and-error-recovery`: nothing broke.

**Documentation.** The comments in the version catalog. `docs/test-strategy.md` belongs to other active tasks, so it was not changed: its "First result (Task 34)" paragraph still ends with "Three findings with a lower rating remain", which is out of date after this merge.

**Remaining.** After the merge: the three alerts closed as fixed. None was dismissed and nothing is ignored.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/71
