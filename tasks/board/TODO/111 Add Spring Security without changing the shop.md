# Task 111: Add Spring Security without changing the shop

**Priority:** HIGH

[tag:phase-5] [tag:backend] [tag:security] [tag:M]

**Issue:** #167

**Description:** Spring Security closes every path and changes headers as soon as it is on the classpath. Add it alone first, with everything still open, so that a problem with it is not mixed with the accounts.

**Acceptance criteria:**
- [ ] Every page, endpoint, health check and API document of today works as before without logging in.
- [ ] A 401 or a 403 raised by the security filters is Problem Details like any other error. Today errors from a filter do not pass through `GlobalExceptionHandler` (`docs/api-conventions.md`, section 7, "Limit").
- [ ] The caching of the pages and of the catalogue does not change, and carts keep `no-store`.
- [ ] No existing test is weakened. If the setup of a test has to change, the card lists it with the reason.

**Verification:**
- [ ] `./gradlew build` passes, and `apiRegressionTest` passes against the stack.
- [ ] Every Playwright test passes against the stack.
- [ ] The headers of a page, of `/api/records` and of a cart, before and after, are in the card.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 110

**Parent:** None

**Children:** None

**Files likely touched:**
- `gradle/libs.versions.toml`, `app/build.gradle.kts`
- A security configuration class in `app`, and its tests
- `docs/api-conventions.md` (section 7)

**Estimated scope:** M

**Notes:**
- Check the starter and its test support in the official documentation of the Spring Boot version of the catalogue.
- By default Spring Security adds `Cache-Control: no-store` to answers that have no such header. That can switch off the memory of the browser for Back (Task 99).
- The slice tests (`@WebMvcTest`) load the security configuration too, or its defaults.
- `dependency-scan` checks the new libraries.
