# Task 44: Fix backtracking regex in the Postgres version test

**Priority:** LOW

[tag:phase-1] [tag:bugfix] [tag:sonarcloud] [tag:S]

**Description:** Owner request (2026-12-17). SonarCloud reports one open issue in a test this repository owns:

| Field | Value |
|---|---|
| Issue | [`AaKDYldcyJMM7eUum3nW`](https://sonarcloud.io/project/issues?id=CarlosOlles_vinyl-shop-qa-showcase&open=AaKDYldcyJMM7eUum3nW) |
| Rule | `java:S8786` Regular expressions should not cause non-linear backtracking |
| Type / severity | Code smell, MAJOR (impact: reliability, MEDIUM) |
| File | `app/src/test/java/io/github/carlosolles/vinylshop/ApplicationIntegrationTest.java`, line 95 (`runsOnThePinnedPostgresVersion`) |
| Message | Simplify this regular expression to reduce its runtime, as it has super-linear performance due to backtracking. |

The test derives the expected server version from `PostgresTestcontainer.IMAGE` (`postgres:18.7-alpine`) with `replaceAll("^postgres:([0-9.]+).*$", "$1")`. `[0-9.]+` and the following `.*` can both match the same characters, so the engine backtracks. The input is a short constant, so there is no real runtime risk: the priority is LOW because this is a clean-up, not a defect users can hit. It is still worth fixing so the SonarCloud dashboard of a QA showcase stays clean without suppressions.

Possible fixes (pick one and check it against the `java.util.regex.Pattern` docs): match only the version prefix with `Matcher.find()` on `^postgres:(\d+(?:\.\d+)*)`, use a possessive quantifier (`[0-9.]++`), or drop the regex and take the text between `:` and the first `-`.

**Acceptance criteria:**
- [ ] The regex at line 95 is replaced by an expression or string operation without overlapping quantifiers; SonarCloud no longer reports `AaKDYldcyJMM7eUum3nW` after the merge to `main` is analysed.
- [ ] The test still guards the same risk: it fails if the running server's version does not start with the version in the pinned image tag. Its assertion is not weakened (CONSTRAINTS.md).
- [ ] The change is behaviour-preserving for the current tag `postgres:18.7-alpine` and for a tag without a suffix (e.g. `postgres:18.7`); if the parsing moves to a helper, that helper has a unit test covering both.
- [ ] No `// NOSONAR`, rule exclusion or `.sonarcloud.properties` change is used to hide the issue.
- [ ] Comments explain why, not what (CLAUDE.md).

**Verification:**
- [ ] `./gradlew :app:test --tests '*ApplicationIntegrationTest'` passes (needs Docker).
- [ ] `./gradlew build` passes.
- [ ] `pr-gate` is green on the task PR, and the SonarCloud analysis of `main` after the merge shows the issue closed.

**Dependencies:** None (does not block or wait for any checkpoint).

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/test/java/io/github/carlosolles/vinylshop/ApplicationIntegrationTest.java`

**Estimated scope:** Small
