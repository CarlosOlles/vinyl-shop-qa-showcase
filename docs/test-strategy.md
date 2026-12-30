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
| **Unit** | JUnit 6 (Jupiter), Mockito, AssertJ; Vitest on the frontend, with jsdom for the code that needs a DOM | Business rules: cart total, discounts, rounding, search normalisation (accents), validations; pure frontend logic; how the pages react to the shopper and to the API's answers | `app/src/test`, `frontend/src/**/*.test.ts` | Every PR |
| **Integration (slices)** | `@WebMvcTest` + MockMvc with the service mocked; `@DataJpaTest` + Testcontainers (real PostgreSQL) | Controllers (status codes, validation, serialisation, error format) and queries and filters against real PostgreSQL | `app/src/test` | Every PR |
| **Service integration** | `@SpringBootTest` + Testcontainers; WireMock for any external HTTP dependency | Service and database flow without a browser | `app/src/test` | Every PR |
| **Contract (frontend ↔ API)** | Pact JS + Vitest (consumer), `pact-jvm` on JUnit 6 (provider; its artifact is still named `junit5`), `openapi-diff` against the committed OpenAPI baseline | The API keeps returning exactly what the frontend uses (fields, types, formats, status codes, errors), and the frontend relies on nothing the API does not promise | `frontend/src/**/*.pact.test.ts`, `frontend/pacts/`, `app/src/test`, `app/src/openApiDiff`, `docs/openapi.yaml` | Every PR |
| **API E2E** | REST Assured + JUnit 6 (Jupiter), responses validated against the OpenAPI schema | Full flows through the running API: search, cart, checkout, authentication and permissions, error codes | `api-tests/` | PR (smoke) + nightly (full) |
| **UI E2E** | Playwright + TypeScript (page objects, fixtures) | Golden paths and the critical cases that need a browser. State is prepared through the API, not the UI | `e2e/` | PR (`@smoke`) + nightly (`@regression`) |
| **Test quality** | PIT (mutation testing), JaCoCo (coverage) | Whether the unit tests catch real changes in the code, not just execute it, and which code no test runs | `app/build.gradle.kts` | Nightly |

The layers map to the risks they own. A layer higher up keeps only the representative cases that prove the wiring; the variants stay below. For example, search variants (case, extra spaces, special characters, empty term) are covered by integration tests, and the UI keeps a single "search without accents finds the accented record" case.

## Principles

1. **Lowest layer first.** Each case is tested at the lowest layer that can catch it. Anything that does not need a browser does not go into UI E2E; anything that does not need the running application does not go into API E2E.
2. **No duplication across layers without a reason.** When a case appears in more than one layer, each occurrence covers a different risk (for example, the rule in a unit test and its wiring in an E2E test). The traceability matrix (`docs/traceability.md`) shows this per acceptance criterion.
3. **Real dependencies where behaviour differs.** Tests that touch the database use real PostgreSQL through Testcontainers, never an in-memory substitute ([ADR 0001](adr/0001-testcontainers-instead-of-h2.md)).
4. **Independent tests.** Every test creates its own data, does not depend on execution order, and leaves the environment clean.
5. **A test that catches a real bug is never skipped.** It stays red until the fix lands. Assertions and thresholds are never weakened to get a green build.
6. **Flaky tests are investigated, not hidden.** Retries exist to detect flakiness. A test that passes only on retry is reported as flaky, logged and fixed.
7. **No fixed waits.** UI tests wait for conditions (web-first assertions, network events), never for time (`waitForTimeout` is not used).
8. **Tests document themselves.** Every test class or file has a header stating its pyramid layer, the risk it covers, why it sits at that layer, and what is real and what is mocked. Non-obvious tests name the edge case they check. Comments explain why, not what. A test class with `@Nested` classes keeps at least one test directly in the outer class: SonarCloud's automatic analysis runs without the JUnit library, so from reading its rule `java:S2187` we expect it not to look inside the nested classes and to report the class as one without tests.

## PR fast suite and nightly full regression

Two pipelines split the work ([ADR 0002](adr/0002-fast-pr-suite-and-full-nightly-regression.md)).

| Suite | Trigger | Contents | Purpose |
|---|---|---|---|
| **Fast suite** (`pr.yml`) | Every pull request to `main`; required check for merging | Build, unit, integration (Testcontainers), contract (Pact consumer, provider verification, pact drift check, `openapi-diff`), API smoke, UI `@smoke`, frontend coverage, dependency scan | Shift-left: a defect in anything this suite covers blocks the merge and never reaches `main` |
| **Full regression** (`nightly.yml`) | Daily schedule + manual dispatch | Every layer in full: all API E2E, all UI `@regression`, mutation testing, coverage, unified report, Slack notification | Catches defects that live between pieces tested on their own: combined features, flows across services, frontend wiring across pages |

Because every rule is tested at the lowest layer that can catch it, a defect that breaks a single rule is caught on the pull request. A defect reaches the nightly only when it lives between pieces that each pass their own tests. The bug log records both outcomes.

**Order in the pull request.** Lint and the frontend unit tests run first, then the contract tests next to the backend build. API smoke and UI smoke come last and share one running stack. Each layer runs once, so a red job names the layer that found the defect.

**Order in the nightly.** There is none: the layers run next to each other and none waits for another, so one failure never hides what the others would say. The UI tests run even when an API test failed. Mutation testing has a job of its own and the backend coverage gate a step of its own, so a red run shows whether a test failed or a threshold was missed. The run is scheduled for 00:45 in Madrid, in summer and in winter, but GitHub [does not guarantee the time](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#schedule): with the earlier schedule, 01:07 UTC, the first three runs started six to six and a half hours later, between 07:10 and 07:38 UTC. So the result may only be there in the morning. It also starts by hand with `gh workflow run nightly.yml`. Reports, traces and logs are kept for 30 days, also for green runs.

**Results per layer.** The summary page of each run shows how many tests were run, passed, failed, flaky and skipped in each layer. The script behind it (`.github/scripts/test-summary.mjs`) also fails the pipeline in two cases no test tool reports: a skipped test, and a suite that left no results. A layer can have several suites (the contract layer has the Pact consumer tests, the provider verification and the OpenAPI export), and each must have run at least one test, so one that stops running is not hidden by the others. The expected suites are the same in both pipelines except for the API: the nightly runs `apiRegressionTest` alone, which includes the smoke tests. A flaky test is listed but does not fail the run; it gets an issue and is fixed. Gradle runs unit and integration tests in the same task, so the script tells them apart by the class: one annotated with `@SpringBootTest`, `@WebMvcTest` or `@DataJpaTest` counts as integration, any other as unit.

**Slack message.** After every nightly run, also a failed or cancelled one, the `notify-slack` job posts the result to Slack (`.github/scripts/slack-message.mjs`): ✅ or ❌, branch and commit, duration, the jobs that did not succeed, the numbers of each layer and links to the reports and the run. The numbers come from the same functions as the summary page. A layer without a report says "no results" instead of showing zeros. The webhook is the repository secret `SLACK_WEBHOOK_URL`: without it nothing is posted and the job passes. If Slack does not answer in 10 seconds, or the connection fails, the script tries once more, so in rare cases the message arrives twice. If there is no answer again, or Slack rejects the message, the job fails, so a lost message or a broken webhook is noticed.

### Test report

The nightly puts every test of every layer in one Allure report, with failures by category and the history of the last 30 runs, and publishes it on GitHub Pages together with the pyramid page below. Only runs on `main` are published, also those with failed tests. While GitHub Pages is not enabled, the run says so in a notice and the report is only its `test-report` artifact. Playwright's own HTML report, with the traces, stays in the `reports-e2e` artifact.

The categories, how the history survives, and what is kept out of a public page are in [`allure/README.md`](../allure/README.md).

### Test pyramid report

The nightly also writes the pyramid as a page: tests and cases per layer, how the cases ended, the commit and the date. It is part of the test report above, and also the `test-pyramid` artifact of each [nightly run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/workflows/nightly.yml). The numbers come from the reports of the run, so no document has to repeat them.

**Which layer a test belongs to.** The suite that runs it decides. Only `./gradlew :app:test` runs more than one layer; there, the annotation on the class decides.

| Layer on the page | Rule |
|---|---|
| Unit, frontend | Runs in `npm test` |
| Unit, backend | Runs in `:app:openApiDiff`, or in `:app:test` without any sign of a Spring context or a container |
| Integration slice, web | Runs in `:app:test`, class annotated with `@WebMvcTest` |
| Integration slice, data | Runs in `:app:test`, class annotated with `@DataJpaTest` |
| Service integration | Runs in `:app:test`, class annotated with `@SpringBootTest` |
| Contract | Runs in the Pact consumer tests, `:app:contractTest` or `:app:openApiExport` |
| API E2E | Runs in `:api-tests:apiRegressionTest`, which includes the smoke tests |
| UI E2E | Runs in Playwright |

**A test without a layer fails the report**, and no page is written. This happens when:

- a class in `:app:test` has two of the three annotations;
- a class has none of them but is more than a unit test: another `@...Test` annotation on the class (`@JsonTest`, or one of our own), an import of Spring's test context or of Testcontainers, or a base class, which could bring the annotation with it;
- a Gradle test task writes its results to a folder that no layer reads.

To add a kind of test, add its rule to `.github/scripts/test-pyramid-report.mjs` and to this table. The nightly runs this check; a pull request does not.

**Tests and cases.** A parameterised test is one test and runs one case per set of data. The JUnit reports list only cases, so the script counts the tests in the source of the files that ran: `@Test` methods and their variants, and `it()` or `test()` calls. Two more things fail the report, because the count would be wrong: a file that ran cases but has no test the script recognises, and a file with more tests than cases when none of them failed. With a failure the second is normal: a file that fails before its tests start (a broken import, an exception in `@BeforeAll`) reports one failed case for all of them. The page then shows that case and still counts every test in the file. Playwright's report has both numbers. The provider verification is one test with a case per interaction.

**Locally.** `node .github/scripts/test-pyramid-report.mjs` writes `build/test-pyramid/index.html` from the reports in the working copy. A layer that has not run shows zero, and the page says that its results are missing.

## API end-to-end tests

The suite in `api-tests/` runs against an already running application and only talks HTTP to it.

- **What it covers.** Flows that chain several requests: search, add to cart, change the quantity and read the total; adding a record twice, removing it and removing it again; two carts that never affect each other; walking every page of a filtered search. Each area also keeps a few representative 400 and 404 cases. The variants of each rule stay in `app/src/test`.
- **Schema validation on every request.** `OpenApiValidation` checks each `/api` answer against the committed baseline `docs/openapi.yaml`, not against the specification the running application serves: an application that changed its own specification would otherwise validate itself. An undocumented status, content type or member fails the test. What the specification says about the request is ignored only when the API rejected it with a 400, because the error tests send invalid requests on purpose.
- **What the schema cannot check.** Values, and the members of an error: the `ProblemDetail` schema requires none. `ProblemDetails` asserts `title`, `status`, `detail` and `instance` explicitly.
- **Checking the checker.** `OpenApiValidationTest` feeds the validation canned answers that break the contract and expects each to be rejected, because a healthy application never sends one. It sends nothing over the network and runs on every pull request, next to the smoke tests.
- **Data.** Each test creates its own carts. The catalogue is read-only, and ids and expected results come from the API, so the same suite runs against any environment.
- **Tags.** `smoke` marks one happy path per area (catalogue list, record detail, cart total) and runs on every pull request; the full suite runs every night.

## Frontend tests with an emulated DOM

`npm --prefix frontend test` runs two groups of Vitest tests:

- **Logic** (`*.test.ts`) runs in plain Node. The modules that decide what to show (`*-view.ts`, `state/`, `api/`) do not touch the DOM, and running their tests without one keeps it that way.
- **Page wiring** (`*.dom.test.ts`) runs with [jsdom](https://github.com/jsdom/jsdom), a DOM written in JavaScript. A test opens a page's real entry module, clicks and types, and checks what a shopper notices: what is shown or announced, what is sent to the API and where the focus goes. Only `fetch` is replaced (`frontend/test-support/`), so the API client and the cart store are the real ones.

**Why here and not only in Playwright.** The rules of the wiring depend on the order of events: a second click that arrives after the line has moved, or an answer that arrives when a newer change is already waiting. A test with an emulated DOM decides that order, runs in milliseconds and blocks the pull request.

**Why jsdom and not happy-dom.** Happy-dom is faster, but [Vitest's guide](https://vitest.dev/guide/environment) warns that it lacks some APIs. The whole suite takes a few seconds, so speed does not justify the risk of a gap that looks like a bug in the shop, or hides one.

**What it cannot prove.** These stay in Playwright:

| Not proven by jsdom | Because | In Playwright |
|---|---|---|
| Layout and visibility | It calculates no layout, and these tests do not load the styles | Actions and `toBeVisible` need elements that are really on screen |
| Navigation, reload, Back and the browser's cache | It does not navigate; the tests set the address or record the one that would be opened, and send the `pageshow` event themselves | `navigation.spec.ts`, `cart.spec.ts`, `filters.spec.ts` |
| Real focus and keyboard use | It only tracks which element has the focus. It does not move it with Tab or show it | Not covered by an automated test today |
| Restoring a page from the browser's memory | The event is simulated | Not covered: Playwright's Back always reloads the page |
| That the frontend and the API agree | The answers are written by hand | The Pact tests, and every Playwright test |

**Overlap.** "Try again" on the catalogue is tested in both. The Playwright case proves that the packaged shop recovers with the real API, but runs only at night; the one here also checks the focus and blocks the pull request. Adding to the cart and applying filters also appear in both, here for the exact request or address and there for the result with real data. So does the rule that the error of a failed cart change stays when a later change succeeds: here it blocks the pull request, and `cart.spec.ts` checks it at night with two different records and the real API.

## Contract testing

The frontend and the API live in the same repository but are treated as if separate teams owned them: the contract ties them together, not the fact that they are deployed together. Pact checks what the consumer actually uses; `openapi-diff` checks what the provider publishes. Neither replaces the other ([ADR 0004](adr/0004-pact-in-addition-to-openapi-checks.md)).

- **Consumer side.** Every function in the frontend API client (`frontend/src/api/`) has its own Pact test, run with Vitest against the Pact mock server. Matchers check type and format (for example, prices as decimal strings with two decimals), not exact values, so the contract is not brittle.
- **Provider side.** `FrontendContractVerificationTest` in `app/` starts the application on a real port with `@SpringBootTest` and Testcontainers and replays every interaction with `pact-jvm`, one test per interaction. Provider states (for example, "a record with stock 0 exists") set up data with the same builders as the integration tests and return the generated record and cart ids, which Pact puts into the request. An interaction whose state has no method in the test fails.
- **Committed contracts.** Pact files are committed in `frontend/pacts/`; no broker is needed. A clean checkout verifies the provider without running the frontend first, and any contract change shows up in the pull-request diff.
- **Drift check.** The PR pipeline regenerates the pact files and fails if the result differs from the committed files, so a stale contract cannot pass.
- **Separate suite.** Contract tests run on their own (`npm run test:pact` on the consumer side, `./gradlew contractTest` for the whole chain), separate from the unit suites (`npm test`, `./gradlew test`), so each layer reports its own results. `./gradlew contractTest` regenerates the pact and then verifies the API against it; `./gradlew :app:contractTest`, which is part of `./gradlew build`, only verifies the committed pact and never rewrites it.
- **OpenAPI baseline.** The specification generated by springdoc is compared with the committed baseline `docs/openapi.yaml`. A breaking change (removed field, changed type, narrowed enum) fails the pull request, and so does any undeclared change: the baseline is updated on purpose (`./gradlew updateOpenApiBaseline`), never left stale. REST Assured tests also validate every response against the schema. Details in [OpenAPI baseline](#openapi-baseline).
- **Out of scope.** Business logic and UI behaviour stay in unit and E2E tests. The contract only guarantees that the frontend and the API speak the same language.

### Updating `pact-js`

Every update of `@pact-foundation/pact` fails in the `contract` job until the pact is generated again ([example](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51252474798)). The library writes its own version into the file, and the drift check accepts no difference. Dependabot changes only `package.json` and the lockfile, so its pull request keeps the pact of the old version.

**How to recognise it.** The step "The committed pact is up to date" fails and prints the difference. Only version numbers under `metadata` change: always `pact-js`, and also `ffi` and `models` under `pactRust` when the update brings a new version of the native library that writes the file:

```diff
   "metadata": {
     "pact-js": {
-      "version": "17.1.4"
+      "version": "17.1.5"
     },
```

**What to do.** On the branch of the pull request, with a running Docker engine:

1. Run `./gradlew contractTest`. It installs the new version, writes the pact again and verifies the API against it.
2. Run `git diff frontend/pacts` and check that only those version numbers differ.
3. Commit `frontend/pacts/` to the same branch. Never edit the file by hand.

**If anything else differs**, for example in `interactions` or in `pactSpecification`, treat it as a real change of the contract, even if the provider verification passes. Find out what the new version does differently, and explain it in the pull request before committing the file.

### OpenAPI baseline

[`docs/openapi.yaml`](openapi.yaml) is the published API, committed. `./gradlew openApiCheck` compares it with the live API. It is part of `./gradlew build`; the pull request runs it in the `contract` job.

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

Coverage finds code that no test runs. It does not say that the code is tested well, which is why mutation testing sits next to it. The thresholds come from [`CONSTRAINTS.md`](../CONSTRAINTS.md).

**Backend.** JaCoCo measures `app`, with nothing excluded.

- **Command.** `./gradlew :app:jacocoTestCoverageVerification` fails below 80% of lines or 70% of branches. `./gradlew :app:jacocoTestReport` writes the report without checking the thresholds.
- **Report.** `app/build/reports/jacoco/test/html/index.html` for people, `app/build/reports/jacoco/test/jacocoTestReport.xml` for tools.
- **What counts.** Only `./gradlew test`, the unit and integration tests together, so it needs a running Docker engine. The contract verification and the OpenAPI export are not counted: they check the shape of the API, not what the code does.
- **When.** Nightly. It is not part of `./gradlew build`.
- **First result (Task 33).** 97.9% of lines, 87.5% of branches.

**Frontend.** Vitest measures `frontend/src` with V8. Every source file counts, including those no test imports, and nothing is excluded.

- **Command.** `npm --prefix frontend test -- --coverage` fails below 80% of lines. A plain `npm test`, which `./gradlew build` runs, does not measure coverage.
- **Report.** A table in the console and `frontend/coverage/index.html`.
- **What counts.** The logic tests and the page tests together. The contract tests are not counted, so their support code in `src/api` shows as not covered.
- **When.** Every pull request, and locally.
- **First result (Task 47).** 97.3% of lines (534 of 549), up from 33.7% before the page tests. 14 of the 15 lines left are the contract tests' support code; the other is the error for a page without its `#app` element.

## Dependency vulnerabilities

The `dependency-scan` job fails a pull request when a Gradle or npm dependency has a known vulnerability rated high or critical ([`CONSTRAINTS.md`](../CONSTRAINTS.md)). It covers what the application ships, and also the test libraries and the Gradle plugins, because those run on every developer's machine and in CI. Lower ratings are listed in the job summary and handled through Dependabot alerts.

- **How.** A Gradle init script lists every version the build resolves, [`osv-scanner`](https://google.github.io/osv-scanner/) checks that list and every `package-lock.json` file against [osv.dev](https://osv.dev), and `.github/scripts/vulnerability-gate.mjs` applies the severity limit, which the scanner does not have.
- **Malicious packages** have no rating and always fail. Any other advisory without a rating is only listed.

**Two checks.** The scan stops a pull request; the alerts keep watching `main` between pull requests.

| | Scan of the pull request | Dependabot alerts |
|---|---|---|
| **What it checks** | Gradle and npm dependencies of the pull request | The same dependencies, on `main` |
| **Where the versions come from** | The init script and the `package-lock.json` files | For Gradle, `.github/workflows/dependency-graph.yml` submits what the build resolves after each push to `main`; GitHub reads the `package-lock.json` files itself |
| **When a new advisory shows up** | In the next run of the pipeline | When GitHub publishes it, without a run |
| **Effect** | High or critical fails `pr-gate` | None on the pipeline; lower ratings are followed up here |
| **Where to see it** | Summary of the `dependency-scan` job | Dependabot alerts in the repository's Security tab, for people with access to them. `scope:runtime` shows what the application ships, `scope:development` the tests, tools and Gradle plugins |

The list of dependencies itself is under Insights, Dependency graph. The workflow does not run on pull requests, because submitting needs a token with write access.

**Why not GitHub's dependency review action.** It only looks at the dependencies a pull request changes, so it would not report an advisory published for one that is already there, and the rule is 0 vulnerabilities, not 0 new ones. For Gradle it also needs the resolved dependencies submitted to GitHub first, which takes a repository setting or a token with write access. `osv-scanner` needs neither, and no secret.

**What this costs.** A new advisory can turn a pull request red that did not touch any dependency. That is intended: the rule is about the state of the project.

**When it fails.**

1. Update the dependency that brings the vulnerable library. `./gradlew :app:dependencyInsight --configuration <configuration> --dependency <name>` shows which one it is.
2. If that dependency has no fixed release, raise the library itself with a constraint, as under "Security floors" in `gradle/libs.versions.toml`.
3. If there is no fix at all, the owner decides: an exception goes into `CONSTRAINTS.md` with an expiry date.

**Run it locally** (needs a running Docker engine; in Git Bash, prefix `docker` with `MSYS_NO_PATHCONV=1`):

```sh
./gradlew -I .github/scripts/resolved-dependencies.init.gradle.kts resolvedDependencies
docker run --rm -v "$PWD:/src:ro" -w /src ghcr.io/google/osv-scanner:v2.7.1 scan source --all-packages --format json -L build/scan/gradle.lockfile -L frontend/package-lock.json -L e2e/package-lock.json -L allure/package-lock.json > build/scan/osv.json
node .github/scripts/vulnerability-gate.mjs build/scan/osv.json build/scan/gradle.lockfile frontend/package-lock.json e2e/package-lock.json allure/package-lock.json
```

**First result (Task 34).** The scan found high or critical vulnerabilities in four libraries: Tomcat in the application, Bouncy Castle, Guava and Jackson 2 in the tests, with an even older Jackson 2 in a Gradle plugin. Spring Boot 4.2.1 fixed Tomcat; the others are the security floors. The three findings with a lower rating, all in tools of the build and the tests, were fixed in Task 50.

## Disabled tests

Rule F1 of [`CONSTRAINTS.md`](../CONSTRAINTS.md) allows no skipped test. The reports of a run enforce it only in part: `test-summary` fails on every skipped test it finds in them, but a run knows only the tests it was going to execute, on that machine. Two kinds of disabled JUnit test stay out of sight:

- An API test that is not a smoke test. Pull requests do not run it, so it would be merged disabled and found by the nightly.
- A condition that is not met on the Linux runners, such as `@DisabledOnOs(WINDOWS)`. No pipeline ever skips it.

So `NoDisabledTestsTest`, a unit test in `app/`, reads the source code instead. It covers every source set except `main` of every Gradle module, found by looking for the folders, and it names the class, the method, the file and the line. It fails on:

- `@Disabled` and every annotation whose name starts with `Disabled` or `Enabled` (the conditions of JUnit and Spring), plus JUnit 4's `@Ignore`, on any kind of test, a class or a `@Nested` class. An annotation of our own that contains one of them is reported where it is declared.
- Assumptions (`assumeTrue`, `assumeThat`, `assumingThat`, `abort`...), which skip a test from inside.

It is part of `:app:test`, so it runs in `./gradlew build`, on every pull request and every night, and it needs neither Docker nor a running application.

**Why the sources, and not what JUnit reports.** A JUnit listener would see only the tests of its own run, which is the gap described above. The sources are read with the parser of the JDK's compiler and not with a text search, which would also match comments and strings and could not tell which test an annotation belongs to.

**Limits.** A name is all the check knows. It does not see a home-made `ExecutionCondition` registered with `@ExtendWith`, an option such as `@Testcontainers(disabledWithoutDocker = true)`, or a test that lost its `@Test`. The first two still show as skipped in the reports when they skip something in a run; the third is for the review.

**Vitest and Playwright.** Both report every skipped test, also inside a skipped `describe`, `describe.each` or `it.each`, and `test-summary` fails on them. Pull requests run all the Vitest tests, so nothing is left out there. They run only the `@smoke` tests of Playwright, so for the others the lint of `e2e/` rejects every `skip` and `fixme`, conditional ones included.

## Related documents

- Architecture decision records: [`docs/adr/`](adr/)
- Project plan and binding decisions: [`vinyl-shop-qa-showcase-plan.md`](../vinyl-shop-qa-showcase-plan.md)
