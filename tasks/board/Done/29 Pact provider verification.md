# Task 29: Pact provider verification

**Priority:** MEDIUM

[tag:phase-1] [tag:contract] [tag:M]

**Description:** Provider side in `app/` with `pact-jvm` (JUnit 5): starts the app with Testcontainers, implements every provider state and replays the committed frontend pact. The contract layer is its own suite (D11), separate from `./gradlew test`.

**Acceptance criteria:**
- [x] Provider test reads pacts from `frontend/pacts/` (file source; broker optional later) and is tagged `contract`.
- [x] `:app:test` excludes the `contract` tag; a dedicated `:app:contractTest` task runs only it, and `check` depends on it.
- [x] Root task `contractTest` runs the consumer suite first (`npm run test:pact`, which regenerates the pact) and then `:app:contractTest`.
- [x] Every provider state implemented with `TestDataBuilders` (Task 16); cart states create the cart and return its id to Pact, which injects it into the request path (Task 28).

**Verification:**
- [x] `./gradlew contractTest` passes.
- [x] `./gradlew :app:test` does not run the provider test; `./gradlew check` does.
- [x] Manual check: renaming `price` in the DTO makes verification fail (then revert).

**Dependencies:** 28

**Parent:** None

**Children:** None

**Files likely touched:**
- `build.gradle.kts`
- `app/build.gradle.kts`
- `app/src/test/java/.../contract/FrontendContractVerificationTest.java`
- `app/src/test/java/.../support/TestDataBuilders.java`

**Estimated scope:** Medium


## Handoff (round 1, backlog-worker)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/60 (branch `test/29-pact-provider`)

**Summary:** `FrontendContractVerificationTest` replays the 14 interactions of the committed pact against the running application (real port, PostgreSQL in Testcontainers), one test per interaction, with a method for each of the 10 provider states. The API keeps the contract as it is: no product bug and no wrong pact found.

**Files changed:** `app/src/test/java/.../contract/FrontendContractVerificationTest.java` (new), `app/build.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `docs/test-strategy.md`, `CLAUDE.md`, this card.

**Tests:**
- Red: before the states existed, 12 of 14 failed with `MissingStateChangeMethod`; the 2 interactions without a state passed.
- `./gradlew contractTest`: consumer 14 of 14, then provider 14 of 14; `frontend/pacts` has no diff afterwards.
- Real break: renaming `price` to `cost` in `RecordDto` failed the 3 catalogue interactions with `Actual map is missing the following keys: price`. Reverted.
- `./gradlew :app:test --dry-run` does not list `contractTest`; `./gradlew check --dry-run` does.
- `./gradlew build`: successful, with `:app:test` 334 of 334, 0 skipped (no contract test among them), and `openApiCheck` unchanged by the new test dependency. API smoke was not run locally; the PR pipeline runs it.

**Decisions to check in review:**
- **`check` runs only `:app:contractTest`**, on the committed pact. The consumer suite rewrites `frontend/pacts/`, which a normal build should not do; the drift check is Task 34. A changed pact is a declared input, so it is verified again even when no Java code changed.
- **`:app:pactConsumerTest`** is a new task wrapping `npm run test:pact`, so the root `contractTest` can run the consumer first. It is in `:app` because the node plugin is applied there.
- **Only pact-jvm's `junit5` module**, not `spring7`: that one adds Spring placeholders in annotations and a MockMvc target, and neither is needed. Its unused catalog alias is removed.
- **States create their own rows**, even where the seed would do, so the contract does not depend on the seed. `TestDataBuilders` already had all that was needed, so it is unchanged.
- **The cleanup deletes every cart**, not only the ids it saved: the "create a cart" request makes one whose id the test never sees. The seed has no carts.
- JUnit 6 and Java 25: pact-jvm 4.7.7 documents JDK 17 to 27; JUnit 6 is not in its documentation, and is confirmed only by these runs.
- `pact_do_not_track=true` is set on the task, so a run from an IDE does not have it.

**Known noise:** pact-jvm logs `Not all of the 14 interactions were verified` after each of the first 13 interactions. It is a progress message (13 times, none after the last one), not a skipped test.

**Skills used:**
- test-driven-development: the verification ran red without states, then green; the renamed field proved it can fail.
- incremental-implementation: Gradle wiring with a bare test first, then the states, then the root chain, with a run after each.
- source-driven-development: the pact-jvm 4.7.7 READMEs (junit5, spring7, analytics) and its state-change source were read before use.
- api-and-interface-design: used to check the state names and returned values against the contract; no API changed.

**Documentation:** `docs/test-strategy.md` (Contract testing) and `CLAUDE.md` (the new commands; the stale words about `test:pact` are gone). `app/README.md` does not describe tests, so it is unchanged.

**Remaining:** none.


## Review (round 1, reviewer): APPROVED

Reviewed at `776d690` (branch up to date with `main`). No blocking findings.

**Evidence (own runs):**
- `./gradlew :app:pactConsumerTest --rerun :app:contractTest --rerun`: consumer 14 of 14, provider 14 of 14, 0 skipped; `frontend/pacts` unchanged afterwards. The 14 test cases match the 14 interactions of the pact by name.
- Every interaction is really verified: with all 14 expected statuses in the pact changed to 299, all 14 tests failed. Gradle ran the task again for the changed pact alone, so the declared input works. Reverted.
- A renamed response field fails: `price` in `RecordDto` and `total` in `CartDto`, renamed together in the JSON, failed 8 of 14 (3 catalogue, 5 cart) with `Actual map is missing the following keys: price` / `total`. Reverted.
- `:app:test --dry-run` does not list `contractTest`; `check --dry-run` does. The results of `:app:test` contain no contract test.
- `./gradlew build`: successful. `:app:test` 334 of 334 (up to date, not run again), `:app:contractTest` 14 of 14, `openApiCheck` passed. API smoke was not run locally; `build-and-smoke` passed in the PR pipeline.

**Acceptance criteria:** all four met. The states use `TestDataBuilders`; the cart and record ids are returned to Pact and reach the path and the request body.

**API use checked:** the pact-jvm 4.7.7 READMEs confirm the test template, `HttpTestTarget`, `pact_do_not_track` as a system property, JDK 17+ (tested up to 27), and that a run with no pacts fails by default. The junit5 README does not describe `@State` methods that return a map (it refers to the JUnit 4 runner docs); the interactions that use the ids pass, which confirms it here.

**Notes, no action needed:**
- FYI: the `Not all of the 14 interactions were verified` message appears 13 times and is progress noise, as the handoff says.
- FYI: `check` verifies only the committed pact, by design; until Task 34 adds the drift check, a stale pact is not detected by the pipeline.

**Scope and documentation:** only owned paths changed. `docs/test-strategy.md` and `CLAUDE.md` match the behaviour. The worker's skill record is complete and its evidence holds.

**Skills used:** code-review-and-quality, test-driven-development, source-driven-development, api-and-interface-design.
