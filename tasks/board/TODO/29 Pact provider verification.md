# Task 29: Pact provider verification

**Priority:** MEDIUM

[tag:phase-1] [tag:contract] [tag:M]

**Description:** Provider side in `app/` with `pact-jvm` (JUnit 5): starts the app with Testcontainers, implements every provider state and replays the committed frontend pact. The contract layer is its own suite (D11), separate from `./gradlew test`.

**Acceptance criteria:**
- [ ] Provider test reads pacts from `frontend/pacts/` (file source; broker optional later) and is tagged `contract`.
- [ ] `:app:test` excludes the `contract` tag; a dedicated `:app:contractTest` task runs only it, and `check` depends on it.
- [ ] Root task `contractTest` runs the consumer suite first (`npm run test:pact`, which regenerates the pact) and then `:app:contractTest`.
- [ ] Every provider state implemented with `TestDataBuilders` (Task 16); cart states create the cart and return its id to Pact, which injects it into the request path (Task 28).

**Verification:**
- [ ] `./gradlew contractTest` passes.
- [ ] `./gradlew :app:test` does not run the provider test; `./gradlew check` does.
- [ ] Manual check: renaming `price` in the DTO makes verification fail (then revert).

**Dependencies:** 28

**Parent:** None

**Children:** None

**Files likely touched:**
- `build.gradle.kts`
- `app/build.gradle.kts`
- `app/src/test/java/.../contract/FrontendContractVerificationTest.java`
- `app/src/test/java/.../support/TestDataBuilders.java`

**Estimated scope:** Medium
