# Test strategy

This document explains what is tested in the Vinyl Shop, at which layer, when it runs and why. It is the reference that test headers, code comments and pull requests link to. The decisions behind it are recorded as [architecture decision records](adr/).

## Goals

- Catch every defect at the cheapest layer that can catch it.
- Keep the pull-request feedback loop fast enough to be required for merging.
- Cover the risks that only appear when pieces are combined (cross-feature flows, frontend wiring across pages) with a full regression that runs every night.
- Make every layer earn its place: the bug log shows which layer caught each defect, and where (pull request or nightly).

## Pyramid

| Layer | Tools | What it covers | Where it lives | When it runs |
|---|---|---|---|---|
| **Unit** | JUnit 6 (Jupiter), Mockito, AssertJ; Vitest on the frontend | Business rules: cart total, discounts, rounding, search normalisation (accents), validations; pure frontend logic | `app/src/test`, `frontend/src/**/*.test.ts` | Every PR |
| **Integration (slices)** | `@WebMvcTest` + MockMvc with the service mocked; `@DataJpaTest` + Testcontainers (real PostgreSQL) | Controllers (status codes, validation, serialisation, error format) and queries and filters against real PostgreSQL | `app/src/test` | Every PR |
| **Service integration** | `@SpringBootTest` + Testcontainers; WireMock for any external HTTP dependency | Service and database flow without a browser | `app/src/test` | Every PR |
| **Contract (frontend ↔ API)** | Pact JS + Vitest (consumer), `pact-jvm` on JUnit 6 (provider; its artifact is still named `junit5`), `openapi-diff` against the committed OpenAPI baseline | The API keeps returning exactly what the frontend uses (fields, types, formats, status codes, errors), and the frontend relies on nothing the API does not promise | `frontend/src/**/*.pact.test.ts`, `frontend/pacts/`, `app/src/test`, `app/src/openApiDiff`, `docs/openapi.yaml` | Every PR |
| **API E2E** | REST Assured + JUnit 6 (Jupiter), responses validated against the OpenAPI schema | Full flows through the running API: search, cart, checkout, authentication and permissions, error codes | `api-tests/` | PR (smoke) + nightly (full) |
| **UI E2E** | Playwright + TypeScript (page objects, fixtures) | Golden paths and the critical cases that need a browser. State is prepared through the API, not the UI | `e2e/` | PR (`@smoke`) + nightly (`@regression`) |
| **Test quality** | PIT (mutation testing); JaCoCo and Vitest (coverage) | Whether the unit tests catch real changes in the code, not just execute it, and which code no test runs | `app/build.gradle.kts`, `frontend/vitest.config.ts` | Nightly |

The layers map to the risks they own. A layer higher up keeps only the representative cases that prove the wiring; the variants stay below. For example, search variants (case, extra spaces, special characters, empty term) are covered by integration tests, and the UI keeps a single "search without accents finds the accented record" case.

## Principles

1. **Lowest layer first.** Each case is tested at the lowest layer that can catch it. Anything that does not need a browser does not go into UI E2E; anything that does not need the running application does not go into API E2E.
2. **No duplication across layers without a reason.** When a case appears in more than one layer, each occurrence covers a different risk (for example, the rule in a unit test and its wiring in an E2E test). The traceability matrix (`docs/traceability.md`) shows this per acceptance criterion.
3. **Real dependencies where behaviour differs.** Tests that touch the database use real PostgreSQL through Testcontainers, never an in-memory substitute ([ADR 0001](adr/0001-testcontainers-instead-of-h2.md)).
4. **Independent tests.** Every test creates its own data, does not depend on execution order, and leaves the environment clean.
5. **A test that catches a real bug is never skipped.** It stays red until the fix lands. Assertions and thresholds are never weakened to get a green build.
6. **Flaky tests are investigated, not hidden.** Retries exist to detect flakiness. A test that passes only on retry is reported as flaky, logged and fixed.
7. **No fixed waits.** UI tests wait for conditions (web-first assertions, network events), never for time (`waitForTimeout` is not used).
8. **Tests document themselves.** Every test class or file has a header stating its pyramid layer, the risk it covers, why it sits at that layer, and what is real and what is mocked. Non-obvious tests name the edge case they check. Comments explain why, not what.

## PR fast suite and nightly full regression

Two pipelines split the work ([ADR 0002](adr/0002-fast-pr-suite-and-full-nightly-regression.md)).

| Suite | Trigger | Contents | Purpose |
|---|---|---|---|
| **Fast suite** (`pr.yml`) | Every pull request to `main`; required check for merging | Build, unit, integration (Testcontainers), contract (Pact consumer, provider verification, pact drift check, `openapi-diff`), API smoke, UI `@smoke` | Shift-left: a defect in anything this suite covers blocks the merge and never reaches `main` |
| **Full regression** (`nightly.yml`) | Daily schedule + manual dispatch | Every layer in full: all API E2E, all UI `@regression`, mutation testing, coverage, unified report, Slack notification | Catches defects that live between pieces tested on their own: combined features, flows across services, frontend wiring across pages |
| **Post-deploy smoke** (`deploy.yml`) | Push to `main` | Smoke checks against the deployed application | Confirms the deployment itself works |

Because every rule is tested at the lowest layer that can catch it, a defect that breaks a single rule is caught on the pull request. A defect reaches the nightly only when it lives between pieces that each pass their own tests. The bug log records both outcomes.

## API end-to-end tests

The suite in `api-tests/` runs against an already running application and only talks HTTP to it.

- **What it covers.** Flows that chain several requests: search, add to cart, change the quantity and read the total; adding a record twice, removing it and removing it again; two carts that never affect each other; walking every page of a filtered search. Each area also keeps a few representative 400 and 404 cases. The variants of each rule stay in `app/src/test`.
- **Schema validation on every request.** `OpenApiValidation` checks each `/api` answer against the committed baseline `docs/openapi.yaml`, not against the specification the running application serves: an application that changed its own specification would otherwise validate itself. An undocumented status, content type or member fails the test. What the specification says about the request is ignored only when the API rejected it with a 400, because the error tests send invalid requests on purpose.
- **What the schema cannot check.** Values, and the members of an error: the `ProblemDetail` schema requires none. `ProblemDetails` asserts `title`, `status`, `detail` and `instance` explicitly.
- **Checking the checker.** `OpenApiValidationTest` feeds the validation canned answers that break the contract and expects each to be rejected, because a healthy application never sends one.
- **Data.** Each test creates its own carts. The catalogue is read-only, and ids and expected results come from the API, so the same suite runs against any environment.
- **Tags.** `smoke` marks one happy path per area (catalogue list, record detail, cart total) and runs on every pull request; the full suite runs every night.

## Contract testing

The frontend and the API live in the same repository but are treated as if separate teams owned them: the contract ties them together, not the fact that they are deployed together. Pact checks what the consumer actually uses; `openapi-diff` checks what the provider publishes. Neither replaces the other ([ADR 0004](adr/0004-pact-in-addition-to-openapi-checks.md)).

- **Consumer side.** Every function in the frontend API client (`frontend/src/api/`) has its own Pact test, run with Vitest against the Pact mock server. Matchers check type and format (for example, prices as decimal strings with two decimals), not exact values, so the contract is not brittle.
- **Provider side.** `FrontendContractVerificationTest` in `app/` starts the application on a real port with `@SpringBootTest` and Testcontainers and replays every interaction with `pact-jvm`, one test per interaction. Provider states (for example, "a record with stock 0 exists") set up data with the same builders as the integration tests and return the generated record and cart ids, which Pact puts into the request. An interaction whose state has no method in the test fails.
- **Committed contracts.** Pact files are committed in `frontend/pacts/`; no broker is needed. A clean checkout verifies the provider without running the frontend first, and any contract change shows up in the pull-request diff.
- **Drift check.** The PR pipeline regenerates the pact files and fails if the result differs from the committed files, so a stale contract cannot pass.
- **Separate suite.** Contract tests run on their own (`npm run test:pact` on the consumer side, `./gradlew contractTest` for the whole chain), separate from the unit suites (`npm test`, `./gradlew test`), so each layer reports its own results. `./gradlew contractTest` regenerates the pact and then verifies the API against it; `./gradlew :app:contractTest`, which is part of `./gradlew build`, only verifies the committed pact and never rewrites it.
- **OpenAPI baseline.** The specification generated by springdoc is compared with the committed baseline `docs/openapi.yaml`. A breaking change (removed field, changed type, narrowed enum) fails the pull request, and so does any undeclared change: the baseline is updated on purpose (`./gradlew updateOpenApiBaseline`), never left stale. REST Assured tests also validate every response against the schema. Details in [OpenAPI baseline](#openapi-baseline).
- **Out of scope.** Business logic and UI behaviour stay in unit and E2E tests. The contract only guarantees that the frontend and the API speak the same language.

### OpenAPI baseline

[`docs/openapi.yaml`](openapi.yaml) is the published API, committed. `./gradlew openApiCheck` compares it with the live API and is part of `./gradlew build`, so it runs on every pull request.

**How the spec is generated.** springdoc builds it from the running application, which cannot start without PostgreSQL. `OpenApiSpecExportTest` therefore starts the application with `@SpringBootTest` and Testcontainers, calls `/v3/api-docs.yaml` and writes the answer to `app/build/openapi/openapi.yaml`. It is tagged `openapi`: `./gradlew test` excludes it and only the `openApiExport` task, which the check and the update run first, includes it. The build needs a running Docker engine, as the integration tests already do, and no other database setup.

**What makes the output stable.** The spec is OpenAPI 3.0 (`openapi-diff` does not read 3.1), its keys are in alphabetical order (`springdoc` settings in `application.yml`), and MockMvc gives it a fixed server URL without a port. The same code gives the same file on Windows and on the Linux CI runner.

**What fails.** Any difference, including a description or an example. The message says which kind it is, where the first difference is, and what `openapi-diff` found:

| Message | Meaning | What to do |
|---|---|---|
| `BREAKING CHANGE` | An existing client stops working: a removed or renamed field or endpoint, a changed type, a narrowed enum in a request | Not intended: fix the code. Intended: decide it deliberately, explain it in the pull request, then update the baseline |
| `NON-BREAKING CHANGE` | Existing clients keep working: a new field or endpoint, a reworded description | Update the baseline |

**How to update the baseline on purpose.** Run `./gradlew updateOpenApiBaseline`, review the diff of `docs/openapi.yaml` and commit it together with the code that changed the API. Never edit the file by hand. No build or pipeline updates it.

The comparison (`OpenApiBaselineCheck`) and its unit tests are in `app/src/openApiDiff`, separate from the other tests because `openapi-diff` and springdoc need different major versions of swagger-core.

## Mutation testing

Coverage shows which lines the tests execute; mutation testing shows whether the tests would notice if those lines were wrong. PIT (Gradle plugin `info.solidsoft.pitest`) makes one small change at a time to the compiled code, such as `<` becoming `<=`, a returned value becoming `null` or a call being removed. Each changed copy is a **mutant**. PIT runs the unit tests that cover the changed line against it: if one fails, the mutant is killed; if all pass, it survives.

- **Command.** `./gradlew :app:pitest`. It takes well under a minute and needs no Docker engine.
- **Threshold.** At least 80% of the mutants killed ([`CONSTRAINTS.md`](../CONSTRAINTS.md)); below that the task fails.
- **When.** Nightly, as part of the full regression. It is not part of `./gradlew build`.
- **Scope: only `domain` and `service`.** They hold the business rules, where a surviving mutant is a real gap. Most mutants in controllers, repositories and configuration would change framework wiring, which only slow Spring tests can notice.
- **Only unit tests.** The `*IntegrationTest` classes are left out. PIT runs tests again for every mutant, and each run would need a Spring context and a PostgreSQL container. This is why the services have Mockito unit tests in addition to their integration tests. A new test in these packages that needs Spring or Docker must be named `*IntegrationTest`.

**How to read the report.** Open `app/build/reports/pitest/index.html` and go to a class. Green lines have all their mutants killed; red lines have at least one that was not. The list under the source names each mutant and its result:

| Result | Meaning | What to do |
|---|---|---|
| `KILLED` | A test failed, as it should | Nothing |
| `SURVIVED` | Tests run the line, but none checks what it does | Add or sharpen an assertion, often for a boundary value |
| `NO_COVERAGE` | No unit test runs the line | Add a unit test, unless a higher layer is the right place for it |
| `TIMED_OUT` | The change caused an endless loop; counts as killed | Nothing |

*Test strength* in the summary is the score without the `NO_COVERAGE` mutants. A mutant can also be equivalent: the changed code behaves the same, so no test can kill it. That is one reason why the threshold is not 100%.

**First result (Task 33).** 70 of 78 mutants killed (90%), and none survived (test strength 100%). The other 8 are `NO_COVERAGE`: the plain getters `Cart.getId` and seven of `Record`. The repository and API tests check those values, and a unit test that only calls a getter would raise the score without covering a risk, so none was added.

## Coverage

Coverage finds code that no test runs. It does not say that the code is tested well, which is why mutation testing sits next to it. Both thresholds come from [`CONSTRAINTS.md`](../CONSTRAINTS.md), and nothing is excluded from either measurement.

| Code | Tool | Threshold | Command | Report |
|---|---|---|---|---|
| Backend (`app`) | JaCoCo | 80% of lines, 70% of branches | `./gradlew :app:jacocoTestCoverageVerification` | `app/build/reports/jacoco/test/html/index.html`, and `jacocoTestReport.xml` one folder up |
| Frontend (`frontend/src`) | Vitest with `@vitest/coverage-v8` | 80% of lines | `npm --prefix frontend test -- --coverage` | `frontend/coverage/index.html` |

- **Backend.** Measured over `./gradlew test`, the unit and integration tests together, so it needs a running Docker engine. The contract verification and the OpenAPI export are not counted: they check the shape of the API, not what the code does. `./gradlew :app:jacocoTestReport` writes the report without checking the thresholds. Runs nightly, not in `./gradlew build`. First result (Task 33): 97.9% of lines, 87.5% of branches.
- **Frontend.** Measured over the unit tests (`npm test`), counting every file in `src`, also those no test imports. **The threshold is not met yet:** 33.7% of lines (185 of 549), because the modules that build the pages need a DOM and the unit tests run without one. How to close the gap is an open owner decision in Task 33.

## Related documents

- Architecture decision records: [`docs/adr/`](adr/)
- Project plan and binding decisions: [`vinyl-shop-qa-showcase-plan.md`](../vinyl-shop-qa-showcase-plan.md)
