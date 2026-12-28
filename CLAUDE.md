# CLAUDE.md

Portfolio project: a small online record shop (Spring Boot + PostgreSQL + vanilla TypeScript frontend) whose real purpose is to show a complete QA automation setup. The full plan is in [`vinyl-shop-qa-showcase-plan.md`](vinyl-shop-qa-showcase-plan.md); decisions D1–D12 at the end of it are binding. The repo is public at `github.com/CarlosOlles/vinyl-shop-qa-showcase` (MIT) from the first push.

## Backlog
- Tasks.md board in [`tasks/board/`](tasks/board/); ordered index in [`tasks/plan.md`](tasks/plan.md); workflow and the `docker run` command in [`tasks/README.md`](tasks/README.md).
- Move cards one lane at a time (`TODO` → `In Progress` → `To Review` → `In Review` → `Done`). Never mark your own work `Done`.
- Checkpoint cards (`C1`…`C10`) are verification tasks: collect the evidence, then stop with a `NEEDS-OWNER` question. Only the owner signs them off, and the tasks after a checkpoint depend on it.
- How skills, the board and the orchestrator work together is documented in [`docs/ai-assisted-development.md`](docs/ai-assisted-development.md). Update it in the same change whenever that workflow changes.

## Rules
- **English everywhere:** code, comments, docs, issues, PRs, commits (conventional commits).
- **One branch and one PR per task**, named `<type>/<ID>-<slug>` (e.g. `feat/17-catalogue-pagination`), squash-merged into `main`. Never commit to `main` directly (the initial commit is the only exception).
- **Lowest layer first:** test each case at the lowest layer that can catch it; UI E2E only for what needs a browser.
- **Never skip a test that catches a real bug**, never weaken an assertion or threshold to get green, never use `waitForTimeout`.
- **Every test class/file has a header** (Javadoc/TSDoc): pyramid layer, risk covered, why this layer, what is real and what is mocked. Non-obvious tests get a comment naming the edge case. Comments explain *why*, not *what*.
- **Config is commented too:** GitHub Actions jobs, PIT, Testcontainers, Playwright, Allure, Slack.
- **Simulated bugs** follow [`docs/simulated-bugs.md`](docs/simulated-bugs.md). Never merge a known bug without the owner's yes for that pull request.
- **Decisions go in `docs/adr/`** and code comments link to them.
- **No secrets in Git**, ever: env vars locally (`.env`, ignored) and GitHub Secrets in CI.
- **Check library usage against official docs** before writing it; versions live in `gradle/libs.versions.toml` and `package.json`.
- **Quality bar:** read [`CONSTRAINTS.md`](CONSTRAINTS.md) before writing code or tests. Do not weaken it to make a change pass; only the owner changes it.

## QA skills
Use the project's skills in `.claude/skills/` for testing work, through the `Skill` tool: a story needs test cases, `story-to-test-cases`; try a running feature, `explore-feature` (needs the Playwright MCP, approved by the owner); write an accepted case, `write-tests`; review a change to tests, `review-test-pr`; a run or test fails, `triage-failure`; the test itself is wrong, `fix-broken-test`.
- They do not see the conversation: pass the whole request, and the path of the working copy if it is not the session's.
- They propose and a person decides. Check the result before using it. If `fix-broken-test` refuses, do not change the test in another way.
- `claude -p` loads the servers of `.mcp.json` without asking: add `--strict-mcp-config`.
- When each one fits and what it gets wrong: [`docs/ai-in-qa.md`](docs/ai-in-qa.md). A change to a skill is evaluated as described there.

## Commands
Filled in as the build exists: each task that adds a build, test or run command adds it here (Tasks 02, 06, 09 and later).

Gradle needs a JDK 17+ on the machine to start (`JAVA_HOME` or `PATH`); it compiles and tests with the Java 25 toolchain and downloads it if no JDK 25 is installed. On Windows, use `gradlew.bat` (or `.\gradlew` in PowerShell).
- `./gradlew build`: compile, test and assemble every module, including the frontend (`npm ci`, `npm test`, `npm run build` through the node-gradle plugin, which downloads the Node version in `frontend/.nvmrc` into `.gradle/nodejs`; no Node install needed).
- `./gradlew projects`: list the modules (`:app`, `:api-tests`).
- `./gradlew :app:build` / `./gradlew :api-tests:build`: build one module.
- `./gradlew javaToolchains`: show which JDK the Java 25 toolchain resolved to.
- `./gradlew :app:test`: run the app's tests. Needs a running Docker engine: the integration tests start PostgreSQL (same image as Compose) with Testcontainers; no `.env` or `DB_*` variables needed. New database-backed tests reuse it with `@Import(PostgresTestcontainer.class)` (`app/src/test/java/.../support/`).
- `./gradlew :app:test --tests '*ApplicationIntegrationTest'`: run one test class.
- `./gradlew openApiCheck`: export the live OpenAPI spec (Testcontainers, needs Docker) and fail on any difference from `docs/openapi.yaml`, saying whether it is breaking; part of `build`. After an intended API change, `./gradlew updateOpenApiBaseline` rewrites the baseline: commit it, and explain a breaking change in the PR. `./gradlew :app:openApiDiff` runs only the comparison's unit tests.
- `./gradlew contractTest`: the whole Pact chain: regenerate `frontend/pacts/` with the consumer tests, then verify the running app against it (needs Docker). `./gradlew :app:contractTest` runs only the provider verification, against the committed pact; it is part of `check` and `build`, not of `:app:test`.
- `./gradlew :app:bootJar`: build the single deployable `app/build/libs/app.jar` with the frontend in its `static/` (ADR 0003); `:app:frontendTest` / `:app:frontendBuild` run the frontend unit tests / Vite build alone (also part of `check` / `processResources`).
- `./gradlew :app:pitest`: mutation testing of `domain` and `service` with their unit tests only (no Docker); fails below 80% killed. Report: `app/build/reports/pitest/index.html`.
- `./gradlew :app:jacocoTestReport`: run `test` and write the coverage report to `app/build/reports/jacoco/test/`; `:app:jacocoTestCoverageVerification` also fails below 80% of lines or 70% of branches. PIT and the coverage check are nightly gates, not part of `build` (`docs/test-strategy.md`, "Mutation testing" and "Coverage").
- Configuration cache (`--configuration-cache`) is not supported yet: node-gradle 7.1.0's `nodeSetup` task cannot be serialized on Gradle 9.

Local database and app (needs a running Docker engine):
- `cp .env.example .env`: once per clone; Compose and `bootRun` both read `.env` (git-ignored, throwaway local values only, ADR 0007). CI creates it the same way.
- `docker compose up -d --wait postgres`: start PostgreSQL 18 and wait until healthy. `docker compose down` stops it; `down -v` also wipes the data.
- `java -jar app/build/libs/app.jar` (with `DB_USERNAME`/`DB_PASSWORD` from `.env` and `SPRING_PROFILES_ACTIVE=local`): run the packaged jar; the shop is at `http://localhost:8080/`.
- `./gradlew :app:bootRun`: run the app with the `local` profile and the `.env` credentials against the Compose database; Flyway applies `app/src/main/resources/db/migration` on startup. Profiles, environment variables and endpoints (`/actuator/health`, `/v3/api-docs`, `/swagger-ui.html`) are in [`app/README.md`](app/README.md).
- `docker compose up --build -d --wait`: build the app image (root `Dockerfile`) and start PostgreSQL plus the app on port 8080; returns once both are healthy. Needs only Docker.
- `docker build --build-arg JAR_SOURCE=prebuilt -t vinyl-shop-app .`: package the jar from `./gradlew :app:bootJar` instead of compiling inside the image (what CI does).

API tests (`api-tests/`, REST Assured against an already running app; start it first with `docker compose up --build -d --wait`):
- `./gradlew :api-tests:apiSmokeTest`: only the `@Tag("smoke")` tests (PR suite).
- `./gradlew :api-tests:apiRegressionTest`: every API test, smoke included (nightly regression).
- Requests to `/api` start with `OpenApiValidation.requestSpec()`, which fails the test when an answer breaks `docs/openapi.yaml`; error answers are also checked with `ProblemDetails`. Tag classes `regression` and one happy path per area `smoke`.
- Base URL: `-Dapi.baseUrl=https://...` on the Gradle command line, or the `API_BASE_URL` environment variable; default `http://localhost:8080`. Both tasks always run (never up to date).
- The module's plain `test` task is disabled, so `./gradlew build` compiles the API tests but never runs them and needs no running app.

Frontend (`frontend/`, Node 24 pinned to an exact version in `frontend/.nvmrc` (read by Gradle, nvm and CI) and to the major in `engines`; run `npm --prefix frontend ci` once first):
- `npm --prefix frontend run dev`: Vite dev server; proxies `/api` to the app on `localhost:8080`.
- `npm --prefix frontend run build`: type-check and build the three pages into `frontend/dist/`.
- `npm --prefix frontend test`: unit tests (Vitest), excluding `*.pact.test.ts`. `*.dom.test.ts` run in an emulated DOM (jsdom) and test the pages through `frontend/test-support/`; every other test runs in plain Node, without a DOM.
- `npm --prefix frontend test -- --coverage`: the same tests, failing below 80% of lines in `frontend/src`; report in `frontend/coverage/index.html`. Not part of `./gradlew build`.
- `npm --prefix frontend run test:pact`: Pact consumer contract tests only; rewrites `frontend/pacts/`, so run the whole suite before committing it.
- `npm --prefix frontend run lint`: ESLint (fails on any warning, `--max-warnings 0`) plus Prettier check; `npm --prefix frontend run format` rewrites formatting.
- `npm --prefix frontend run typecheck`: `tsc --noEmit` only.

UI E2E tests (`e2e/`, Playwright against an already running app; start it first with `docker compose up --build -d --wait`; run `npm --prefix e2e ci` once, and `npx playwright install chromium` in `e2e/` once and after each Playwright update). Conventions, page objects and fixtures are in [`e2e/README.md`](e2e/README.md):
- `npm --prefix e2e run test:smoke`: only the `@smoke` golden path (same as `npx playwright test --grep "@smoke"` in `e2e/`).
- `npm --prefix e2e run test:regression`: only the `@regression` tests; `npm --prefix e2e test` runs everything.
- Base URL: the `E2E_BASE_URL` environment variable; default `http://localhost:8080`.
- `npm --prefix e2e run lint` / `run typecheck` / `run format`: as in the frontend; the lint also rejects `waitForTimeout`, CSS/XPath selectors and skipped or focused tests.

Pipeline scripts (`.github/scripts/`, plain Node, no install):
- `node --test .github/scripts/*.test.mjs`: their unit tests.
- `node .github/scripts/traceability-check.mjs`: check that the files and tests named in `docs/traceability.md` exist and that its summary table is right. Run it after renaming, moving or deleting a test.
- `node .github/scripts/test-pyramid-report.mjs`: write `build/test-pyramid/index.html`, the tests per layer, from the reports in the working copy. Fails when a test belongs to no layer; the rule is in `docs/test-strategy.md`, "Test pyramid report".

Test report (`allure/`, run `npm --prefix allure ci --ignore-scripts` once; details in [`allure/README.md`](allure/README.md)):
- `npm --prefix allure run build`: write `build/test-report/` (Allure with history, plus the pyramid page) from the results in the working copy. The Java suites always leave results; Vitest and Playwright only with their Allure reporter. The entry page gets its screenshots with the Playwright of `e2e/`; without it the build warns and the page has only text links.
- `npm --prefix allure test`: unit tests of the report script; `pipeline-checks` runs them on every pull request.

CI (`.github/workflows/pr.yml`, runs on every pull request to `main` and again on every push to `main`, which saves the Gradle and npm caches that PR runs restore, Task 42). `gh pr checks <PR>` / `gh run watch` follow a run. Jobs, cheap ones first:
- `pipeline-checks`: `actionlint` and the unit tests of the pipeline's scripts (`node --test .github/scripts/*.test.mjs allure/*.test.mjs`), and the check of `docs/traceability.md`.
- `dependency-scan`: fails on a high or critical vulnerability in the Gradle and npm dependencies (`docs/test-strategy.md`, "Dependency vulnerabilities", also for running it locally and fixing a finding).
- `frontend`: lint, then the unit tests with `-- --coverage`. `e2e-lint`: lint and type check of `e2e/`.
- `contract`: `./gradlew contractTest :app:openApiCheck`, then fails if that changed `frontend/pacts/`. After changing the frontend's API client, run `./gradlew contractTest` and commit the pact.
- `build-and-smoke`: `./gradlew build` without the contract and frontend tests, the Compose stack built from that jar (`JAR_SOURCE=prebuilt`), `apiSmokeTest` plus `OpenApiValidationTest`, and Playwright `@smoke`.
- `test-summary`: the table of results per layer on the run's summary page; fails on a skipped test, or when any suite of a layer has no results. `node .github/scripts/test-summary.mjs` prints it locally from the reports on disk, old ones included: delete the `test-results` folders first if in doubt.
- `pr-gate`: fails unless every other job succeeded. It is the only check branch protection requires, so jobs can be added or renamed without touching the repository settings, but each new job must be in its `needs`.

`.github/workflows/dependency-graph.yml` submits the resolved Gradle dependencies to GitHub's dependency graph on every push to `main`, for the Dependabot alerts; it never runs on pull requests.

When a job fails, its reports are uploaded as artifacts: `frontend-coverage`, `contract-reports`, or `test-reports` (Gradle and Playwright reports, traces, Compose logs).

Nightly (`.github/workflows/nightly.yml`, scheduled for 00:45 Madrid time, but GitHub can start it hours later, and on demand with `gh workflow run nightly.yml [--ref <branch>]`): `frontend` (with coverage), `backend` (`:app:test`, `:app:openApiDiff`, `:app:jacocoTestCoverageVerification`), `contract`, `e2e` (`apiRegressionTest`, then every Playwright test) and `mutation` (`:app:pitest`) run in parallel; `test-summary` then runs `test-summary.mjs nightly`, which expects no separate `apiSmokeTest` report. A new suite must be added to `LAYERS` in that script. Artifacts `test-results-<job>` (raw results) and `reports-<job>` are kept for 30 days. `test-report` then builds the artifact `test-report` and extends the test history (`allure-history`, 90 days); `publish-report` puts it on GitHub Pages, only for `main` and only when Pages is enabled. `notify-slack` posts the result with `slack-message.mjs`, also after a failed or cancelled run; without the `SLACK_WEBHOOK_URL` secret it posts nothing and passes.
