# ADR 0008: Problem Details errors, an own page envelope and decimal-string money

- **Status:** Accepted (signed off by the owner on 2026-12-16)
- **Date:** 2026-12-16
- **Related:** D6, D11, [ADR 0004](0004-pact-in-addition-to-openapi-checks.md), [API conventions](../api-conventions.md), Tasks 15, 17, 21, 23, 28, 29, 39

## Context

The Pact contracts (Tasks 28, 29) and the OpenAPI baseline (Task 23) will freeze the API's shape. Three choices affect every endpoint and are expensive to change once frozen: the error format, how pages of results are returned, and how money is written. They have to be fixed before the first endpoint (Task 17).

## Decision

1. **Errors are RFC 9457 Problem Details** (`application/problem+json`) with `title`, `status`, `detail` and `instance`, built in one place (`GlobalExceptionHandler`, a Spring MVC `ResponseEntityExceptionHandler`). `type` is left out, which the RFC reads as `about:blank`. A 5xx always carries the same fixed `detail`; the cause is only logged.
2. **Pages use the API's own envelope**: `content`, `page` (zero-based), `size`, `totalElements`, `totalPages`. Default size 20, maximum 100, larger sizes capped (owner decision, Task 39).
3. **Money is a decimal string with exactly two decimals** (`"19.90"`), computed with `BigDecimal` on the server.

The details are in the [API conventions](../api-conventions.md).

## Alternatives considered

- **A custom error object** (`{"code": ..., "message": ..., "errors": [...]}`). Every client would have to learn it. Problem Details is a standard, Spring MVC produces it for its own exceptions with no extra code, and the frontend's typed error (Task 24) maps one known shape.
- **Spring Boot's default error body** (`timestamp`, `status`, `error`, `path`, optionally `message` and `trace`). Not a standard, and it can carry exception messages and stack traces depending on configuration, which is the leak this decision rules out.
- **An explicit `"type": "about:blank"`.** Spring Framework 7 leaves the member out when it is `about:blank`. Writing it out would need a custom serialiser for no gain: RFC 9457 defines the absent member as `about:blank`, and clients branch on `status`.
- **Spring Data's `Page` or `PagedModel` as the response.** `Page`'s JSON is not a stable format (Spring Data warns against serialising it), and `PagedModel` nests the counts under a `page` object. An own DTO keeps the contract independent of the Spring Data version.
- **Rejecting `size` above the maximum with 400.** Stricter, but less forgiving for clients; the owner chose capping (Task 39).
- **Money as a JSON number.** JavaScript reads it as a binary float, so totals can drift and `19.90` arrives as `19.9`. A string keeps the exact value and a fixed scale the contract can check with a pattern.

## Consequences

- Every endpoint gets the error format for free; controllers and services only throw `ResourceNotFoundException` or `InvalidRequestException`.
- The 5xx rule hides useful detail from clients; diagnosing needs the server log.
- The wording of `detail` stays free to change: contracts match it by type, not value.
- Errors raised before Spring MVC (servlet filters, requests the container rejects) are still rendered by Spring Boot's `/error`; v1 has no filters, and any task that adds one has to keep this format.
- The frontend parses prices as strings and must not do arithmetic on them; totals come from the API.
