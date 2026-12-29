# Task 112: Create an account through the API

**Priority:** HIGH

[tag:phase-5] [tag:backend] [tag:api] [tag:security] [tag:M]

**Issue:** #167

**Description:** A shopper creates an account with an email and a password. This card stores accounts and their role. Logging in is Task 113.

**Acceptance criteria:**
- [ ] A valid email and password create a `customer`. The request cannot choose the role, and no answer contains the password or its hash.
- [ ] The email is unique without regard to capital letters, also when two requests arrive at once. An email that is already used is refused as the conventions say.
- [ ] The length limits of the password are checked at both ends, a character that is not printable ASCII is refused with its own message, and the password is stored only as a slow hash.
- [ ] Each rule has a test at the lowest layer that can catch it, and `docs/openapi.yaml` is updated on purpose without a breaking change.
- [ ] An email that is missing or not valid is a 400 that names the field. Spaces around it are ignored.

**Verification:**
- [ ] `./gradlew build` passes, and `apiRegressionTest` passes against the stack.
- [ ] `./gradlew :app:pitest` stays at or above its threshold.
- [ ] After a sign-up against the stack, neither the log nor the database has the password.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 111

**Parent:** None

**Children:** None

**Files likely touched:**
- `V6__create_user_account.sql`
- The account in `domain`, its repository, service and controller, and their tests
- A new API test class
- `docs/openapi.yaml`, `docs/api-conventions.md`, `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- `user` is a reserved word in PostgreSQL.
- Passwords are stored with BCrypt, which takes 72 bytes, so only printable ASCII is accepted (ADR 0012). Test an accent, an `ñ`, an emoji, the first and the last accepted character (a space and `~`), and a valid password of 64 characters.
- A slow hash makes the tests slow: lower its cost in the tests only, through configuration.
- Tests use invented addresses of `example.com`, a new one each time, because the stack is shared.
