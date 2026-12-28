# Task 113: Log in and log out through the API

**Priority:** HIGH

[tag:phase-5] [tag:backend] [tag:api] [tag:security] [tag:M]

**Issue:** #167

**Description:** Logging in gives the browser a signed token (JWT) with the account and its role, in a cookie. Later requests are recognised by it.

**Acceptance criteria:**
- [ ] The right email and password give the cookie with the attributes of the conventions. A wrong password and an unknown email get the same 401.
- [ ] An endpoint says who is logged in. It answers 401 without a token, and with one that has expired, was changed, or is signed with another key or without a signature.
- [ ] Logging out removes the cookie.
- [ ] The signing key comes from the environment. The app does not start without it or with a short one, and the repository only has a throwaway local value in `.env.example`.
- [ ] The Pact provider verification can log in as a customer through a provider state.
- [ ] Signing up also logs in, with the same cookie.
- [ ] A change that comes from another website is a 403, as the conventions say. The filter is tested with another site, another port, neither header, and each method.
- [ ] The catalogue and the anonymous carts work with a token that is not valid.

**Verification:**
- [ ] `./gradlew build` passes, and `apiRegressionTest` passes against the stack.
- [ ] `./gradlew :app:pitest` stays at or above its threshold.
- [ ] `docker compose up --build -d --wait` works from a clean clone with a new `.env`.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 112

**Parent:** None

**Children:** None

**Files likely touched:**
- The security configuration, a token service and a controller, and their tests
- `application.yml`, `docker-compose.yml`, `.env.example`, `app/README.md`
- The API test class of accounts
- `docs/openapi.yaml`, `docs/api-conventions.md`, `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- Use the JWT support of Spring Security, not code of our own.
- The default margin of 60 seconds for the expiry has to be zero, and the default 401 for any token that is not valid has to be avoided (ADR 0012).
- Check that REST Assured and Pact send a `Secure` cookie to `http://localhost`.
- Expiry is tested with the `Clock` of the app, never by waiting.
- An existing `.env` does not have the new variable: the error has to say what to do.
- A token stays valid until it expires, also after logging out, if somebody copied it. The ADR of Task 110 names this limit.
