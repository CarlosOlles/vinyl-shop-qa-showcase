# Architecture decision records

Each file records one decision: its context, the decision itself, the alternatives and the consequences. Code comments and the [test strategy](../test-strategy.md) link here. New records start from the [template](0000-template.md) and take the next free number; a changed decision gets a new record that supersedes the old one.

| ADR | Decision | Status |
|---|---|---|
| [0001](0001-testcontainers-instead-of-h2.md) | Testcontainers with real PostgreSQL instead of H2 | Accepted |
| [0002](0002-fast-pr-suite-and-full-nightly-regression.md) | Fast suite on pull requests, full regression at night | Accepted |
| [0003](0003-single-deployable.md) | Single deployable: Spring Boot serves the frontend | Accepted |
| [0004](0004-pact-in-addition-to-openapi-checks.md) | Pact consumer-driven contracts in addition to OpenAPI checks | Accepted |
| [0005](0005-multi-page-frontend.md) | Multi-page frontend instead of an SPA router | Accepted |
| [0006](0006-java-25-lts.md) | Java 25 LTS instead of the latest non-LTS release | Accepted |
| [0007](0007-database-settings-from-db-env-vars.md) | Database settings come only from `DB_*` environment variables | Accepted |
| [0008](0008-api-conventions.md) | Problem Details errors, an own page envelope and decimal-string money | Accepted |
| [0009](0009-qa-skills-propose-and-a-person-decides.md) | QA skills link to the project's rules, and a person decides | Accepted |
| [0010](0010-known-bugs-in-main-one-at-a-time.md) | Known bugs may be in `main`, one at a time and with the owner's yes | Accepted |
| [0011](0011-sort-stock-and-discounts-in-the-api.md) | One `sort` value, 409 for a refused change, and flat discount members | Accepted |
| [0012](0012-login-with-a-jwt-in-a-cookie.md) | Login with a JWT in a cookie that scripts cannot read | Accepted |
