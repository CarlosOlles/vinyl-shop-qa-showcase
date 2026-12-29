# ADR 0012: Login with a JWT in a cookie that scripts cannot read

- **Status:** Accepted
- **Date:** 2026-12-29
- **Related:** plan section 3 (v3), [ADR 0003](0003-single-deployable.md), [ADR 0008](0008-api-conventions.md), [API conventions, section 11](../api-conventions.md#11-rules-of-v3), story [#167](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/167), Tasks 110 to 116

## Context

v3 adds accounts, and the plan asks for a login with JWT and two roles. The owner has decided that the login lasts 2 hours, is not renewed, and is kept where the scripts of the page cannot read it. A password has 12 to 64 characters ([questions of Phase 5](../../tasks/plan.md#questions-of-phase-5)).

The pages and the API have one origin (ADR 0003), and the API has one client. The shop is a demo that runs on the computer of the person who tries it, over plain HTTP on `localhost`.

A browser adds a cookie to a request by itself, also when another website starts that request (CSRF). So a login in a cookie needs a protection that a token in a header does not need.

## Decision

1. **The login is a JWT in a cookie** with `HttpOnly`, `Secure`, `SameSite=Strict` and `Path=/api`. It is signed with HS256 and a key from the environment. The server keeps no sessions. The JWT support of Spring Security creates and checks it, and reads it from the cookie with a `BearerTokenResolver` of our own.
2. **Two protections against CSRF.** `SameSite=Strict` is the first. The second is a filter that refuses a change when the browser says that it comes from another origin: `Sec-Fetch-Site`, or `Origin` in a browser that does not send that header. [OWASP](https://cheatsheetseries.owasp.org/cheatsheets/Cross-Site_Request_Forgery_Prevention_Cheat_Sheet.html#fetch-metadata-headers) accepts this method, with that second header as a requirement.
3. **A token that is not valid counts as no token.** Only the requests that need a login answer 401.
4. **Passwords are stored with BCrypt**, with `BCryptPasswordEncoder` of Spring Security and a cost of 12 ([OWASP](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html) asks for at least 10). It is the best known option, and the owner chose it.
5. **A password only has printable ASCII characters**, so accents, `ñ` and emojis are refused at sign-up. BCrypt takes 72 bytes at most. With this rule a character is always one byte, so the longest password has 64 bytes and the limit is never reached.

The details are in the [API conventions, section 11](../api-conventions.md#11-rules-of-v3).

## Alternatives considered

- **The token in `localStorage` and the `Authorization` header.** It is simpler and has no CSRF. But any script that gets into the page could read the token and use it somewhere else for 2 hours.
- **A session on the server** (`JSESSIONID`). For one application it is simpler, and logging out really ends it. The plan asks for JWT, and testing its expiry, its signature and its key is part of what this project shows.
- **The CSRF token of Spring Security** (`csrf.spa()`). It is the option of the framework, but it has two problems here:
  - Every client would have to read a cookie and send a header for each change, also for the anonymous cart. The pact, the API tests and the pages of today would stop working.
  - The resource server of Spring Security skips that check when its resolver finds a token ([`registerDefaultCsrfOverride`](https://github.com/spring-projects/spring-security/blob/7.2.1/config/src/main/java/org/springframework/security/config/annotation/web/configurers/oauth2/server/resource/OAuth2ResourceServerConfigurer.java#L391)). That is right for a header, but not for a cookie. It would look protected and not be.
- **Only `SameSite=Strict`.** It does not separate two ports of the same computer: a page on `localhost:3000` is the same site as the shop on `localhost:8080`. The header does separate them.
- **PBKDF2** (HMAC-SHA256, 600,000 iterations). It has no limit of 72 bytes, so it would accept accents and emojis. It was the first proposal of Task 110, and the owner preferred BCrypt. **Argon2 and scrypt** are what OWASP recommends first, and it keeps BCrypt for older systems. They need one more library.
- **BCrypt with any character, and an error above 72 bytes.** Two passwords of the same length could get different answers, and a shopper does not know what a byte is.
- **A 401 for any request with an old token**, which is what Spring Security does by default. An old cookie would close the catalogue.
- **A second token to renew the login.** It has to be stored and cancelled, and 2 hours are enough for this shop.

## Consequences

- **Limit: logging out only removes the cookie.** Somebody who copied the token before can use it until its 2 hours end. The same happens with a change of role, which only counts from the next login. Changing the key ends every login at once.
- **Limit: a script inside the page cannot read the token, but it can send requests** while the page is open. The pages still have to write data as text and never as HTML.
- **Limit: there is no limit of failed logins**, and a sign-up tells whether an email has an account. The owner accepted both, because the shop is a demo and sends no emails. A public shop would need more.
- **Limit: `Secure` needs HTTPS or `localhost`.** Opening the shop from another device with the address of the computer shows the catalogue, but the login does not work.
- `Secure` cookies on `http://localhost` depend on the client. Task 113 checks the browser of the tests, REST Assured and Pact, and Task 115 the login in a real browser.
- The filter against CSRF is code of our own, so it needs its own tests: another site, another port, no header, and each method (Task 113).
- **Limit: a password cannot have accents, `ñ` or emojis.** The error says so (Task 112), and the sign-up page says it before the shopper types (Task 115).
- BCrypt is slow on purpose. The tests use a lower cost through configuration (Task 112).
- The app does not start without a key, or with one of fewer than 32 bytes (Task 113).
