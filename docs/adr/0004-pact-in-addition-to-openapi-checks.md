# ADR 0004: Pact consumer-driven contracts in addition to OpenAPI checks

- **Status:** Accepted
- **Date:** 2026-12-14
- **Related:** D6, D11, [test strategy](../test-strategy.md#contract-testing), Tasks 23, 28, 29

## Context

The frontend depends on the shape and format of the API's responses: field names, types, the decimal-string format of prices, pagination fields, status codes and the common error format. A change on either side can break the other without failing either side's own tests.

The API publishes an OpenAPI specification (springdoc), and comparing it with a committed baseline using `openapi-diff` catches breaking changes in what the provider declares: removed fields, changed types, narrowed enums. It cannot catch:

- changes that keep the declared type but break the consumer, such as a price serialised as `"19.9"` instead of `"19.90"` (still a `string`);
- behaviour the specification does not describe precisely, such as which status code a specific situation returns;
- what the frontend actually uses, so it cannot tell a harmless change from a breaking one for this consumer.

## Decision

Use both checks, on every pull request:

- **Pact (consumer-driven).** Each function in the frontend API client has a Pact JS test (Vitest) that declares the interaction it expects, using type and format matchers. The generated pact files are committed in `frontend/pacts/` (D11) and replayed against the real provider by a `pact-jvm` test with `@SpringBootTest` and Testcontainers. The PR pipeline regenerates the pacts and fails if they differ from the committed files.
- **OpenAPI baseline (provider-driven).** The generated specification is compared with `docs/openapi.yaml`; any breaking or undeclared change fails the pull request until the baseline is updated on purpose.

Contract tests are a suite of their own, separate from the unit suites on both sides (D11). A Pact broker (PactFlow with `can-i-deploy`) is optional and not required, because consumer and provider share a repository.

## Alternatives considered

- **OpenAPI checks only.** Simpler, but blind to format changes and to what the consumer depends on. Rejected.
- **Pact only.** Covers the consumer's needs, but does not protect the published API surface for other potential clients or document it. Rejected.
- **Broader E2E tests instead of contracts.** Catch the same mismatch, but late, slowly and with poor localisation of the cause. Rejected as the primary safeguard.

## Consequences

- Shape changes are caught by `openapi-diff`; format and behaviour changes that the frontend depends on are caught by provider verification. Both run before merge.
- Contract changes are visible in pull-request diffs (`frontend/pacts/`, `docs/openapi.yaml`).
- Provider states need data builders shared with the integration tests.
- Two tools to learn and maintain.
