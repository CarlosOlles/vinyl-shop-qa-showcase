# Task 100: Missing search tests found at C7

**Priority:** LOW

[tag:phase-4] [tag:testing] [tag:backend] [tag:api] [tag:S]

**Description:** `story-to-test-cases` found two cases of the search without a test. The shop does the right thing in both, so only the tests are missing.

**Acceptance criteria:**
- [x] Searching the name of a label or of a style finds nothing when no artist or title contains it (slice, two tests).
- [x] `CAMARÓN` sent encoded over real HTTP finds the same records as `camaron`, and at least one (API regression).
- [x] Each test is seen failing with the shop broken on purpose.
- [x] The comment in `api-tests/build.gradle.kts` no longer says that every test needs a running app: `OpenApiValidationTest` does not.

**Verification:**
- [x] `./gradlew :app:test` passes, and `apiRegressionTest` passes against the stack.
- [x] `node .github/scripts/traceability-check.mjs` passes, and `pr-gate` is green.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `RecordSearchTest.java`, `CatalogueApiTest.java`
- `api-tests/build.gradle.kts`, `docs/traceability.md`

**Estimated scope:** S

**Notes:**
- The two slice tests were written by `write-tests` at C7.

## Handoff (2026-12-25, round 1)

- **Slice tests:** `searchDoesNotLookInTheLabel` and `searchDoesNotLookInTheStyle` in `RecordSearchTest`. They were written by `write-tests` at C7. I checked them against the seed and changed the terms to the spelling of the catalogue (`Riverside`, `Flamenco`), which was the one finding of `review-test-pr`: a wrong search that compares the case is now found too.
- **API test:** `searchWithAnAccentInTheAddressFindsTheSameRecordsAsWithoutIt` in `CatalogueApiTest`, tagged `regression`. It covers how Tomcat decodes the address, which no other test does with an accent.
- **Seen failing:**
  - Both slice tests, twice: with the label and the style added to the search ignoring case (terms in lower case then), and with both compared exactly (final terms). Only these 2 of 38 failed each time. `RecordSpecifications.java` was restored.
  - The API test, with `SERVER_TOMCAT_URIENCODING=ISO-8859-1` in the app container: only this test failed, 1 of 40.
- **Checks:** `:app:test` 363 of 363. `apiRegressionTest` 40 of 40 against the Compose stack of this branch (project `t100`, removed afterwards). The traceability check passes.
- **Documentation:** the comment in `api-tests/build.gradle.kts` is corrected. `docs/traceability.md` lists the three tests, and story #11 has 2 scenarios at the API layer.
- **Limit:** the pull request pipeline compiles the API test but does not run it, because it is `regression`. The nightly runs it.
- **Skills used:** `test-driven-development` (each test was seen failing), `incremental-implementation` (the slice tests were proved before the API test was run), `review-test-pr` (0 blocking findings, 1 not blocking, fixed).
- **Remaining issues:** none.

## Review (2026-12-25): APPROVED

No blocking findings. Checked again by the reviewer: 40 of 40 API tests against a stack of this branch (project `r100`, removed). With the label added to the search, only `searchDoesNotLookInTheLabel` failed, 1 of 38. The break of the API test (wrong charset in Tomcat) was not repeated.
