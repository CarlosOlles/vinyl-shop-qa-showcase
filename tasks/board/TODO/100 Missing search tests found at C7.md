# Task 100: Missing search tests found at C7

**Priority:** LOW

[tag:phase-4] [tag:testing] [tag:backend] [tag:api] [tag:S]

**Description:** `story-to-test-cases` found two cases of the search without a test. The shop does the right thing in both, so only the tests are missing.

**Acceptance criteria:**
- [ ] Searching the name of a label or of a style finds nothing when no artist or title contains it (slice, two tests).
- [ ] `CAMARÓN` sent encoded over real HTTP finds the same records as `camaron`, and at least one (API regression).
- [ ] Each test is seen failing with the shop broken on purpose.
- [ ] The comment in `api-tests/build.gradle.kts` no longer says that every test needs a running app: `OpenApiValidationTest` does not.

**Verification:**
- [ ] `./gradlew :app:test` passes, and `apiRegressionTest` passes against the stack.
- [ ] `node .github/scripts/traceability-check.mjs` passes, and `pr-gate` is green.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `RecordSearchTest.java`, `CatalogueApiTest.java`
- `api-tests/build.gradle.kts`, `docs/traceability.md`

**Estimated scope:** S

**Notes:**
- The two slice tests were written by `write-tests` at C7.
