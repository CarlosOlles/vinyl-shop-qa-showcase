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
- [x] The test still guards the same risk: it fails if the running server's version does not start with the version in the pinned image tag. Its assertion is not weakened (CONSTRAINTS.md).
- [x] The change is behaviour-preserving for the current tag `postgres:18.7-alpine` and for a tag without a suffix (e.g. `postgres:18.7`); if the parsing moves to a helper, that helper has a unit test covering both.
- [x] No `// NOSONAR`, rule exclusion or `.sonarcloud.properties` change is used to hide the issue.
- [x] Comments explain why, not what (CLAUDE.md).

**Verification:**
- [x] `./gradlew :app:test --tests '*ApplicationIntegrationTest'` passes (needs Docker).
- [x] `./gradlew build` passes.
- [ ] `pr-gate` is green on the task PR, and the SonarCloud analysis of `main` after the merge shows the issue closed.

**Dependencies:** None (does not block or wait for any checkpoint).

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/test/java/io/github/carlosolles/vinylshop/ApplicationIntegrationTest.java`

**Estimated scope:** Small

---

## Handoff (round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/46

**Summary:** `runsOnThePinnedPostgresVersion` no longer uses `replaceAll`. It drops the `postgres:` prefix with `substring` and keeps the text before the first `-`. The assertion (`startsWith(expectedVersion)` on the running server's `server_version`) is unchanged.

**Files changed:** `app/src/test/java/io/github/carlosolles/vinylshop/ApplicationIntegrationTest.java`, this card.

**Decisions:**
- String operation instead of a possessive quantifier: with no quantifier left, there is nothing for `java:S8786` to report. No helper was added: it is two lines with one caller, so no helper test is needed.
- `split("-")` returns the whole string when there is no `-` ("If the expression does not match any part of the input then the resulting array has just one element, namely this string"), which covers a tag without a suffix. Source: https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/String.html

**Tests and results:**
- No test could be red first: the finding is static analysis and the behaviour does not change. Instead, the guard was checked by mutation: with the expected tag temporarily set to `postgres:17.9-alpine`, `runsOnThePinnedPostgresVersion` failed on its assertion (4 tests, 1 failed). The mutation was reverted.
- Old and new expressions compared in a throwaway Java program (not committed): both give `18.7` for `postgres:18.7-alpine`, `postgres:18.7` and `postgres:18.7-alpine3.22`. For a tag with no version (`postgres:latest`) the values differ (`postgres:latest` before, `latest` now), but neither can match a server version, so the test fails in both cases.
- `./gradlew :app:test --tests '*ApplicationIntegrationTest'`: 4/4 passed.
- `./gradlew build`: successful; `app` tests 269/269, 0 skipped.

**Skills used:**
- `test-driven-development`: guard seen failing under the mutation above, then passing on the real code.
- `source-driven-development`: `String.substring` and `String.split` checked in the Java 25 API docs.
- `incremental-implementation`: single slice, focused test and then the full build.

**Documentation:** none needed; no command, configuration or behaviour changed.

**Pending:**
- `pr-gate` on the PR: for the reviewer to confirm.
- **Post-merge:** SonarCloud must show `AaKDYldcyJMM7eUum3nW` closed once `main` is analysed. The first acceptance criterion and the last verification step stay unticked until then; the code half of that criterion (no overlapping quantifiers) is done.

