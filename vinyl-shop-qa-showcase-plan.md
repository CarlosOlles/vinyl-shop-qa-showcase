# Plan: online record shop as a QA portfolio project

> v1.0, reviewed 2026-12-15 before implementation started. This is a living document; the decisions in section 12 are binding.
> Goal: a public repository that shows, through code and documentation, the skills of a **Senior QA Automation Engineer**: test strategy and pyramid, automation at every layer, CI/CD with scheduled runs, failure triage, reporting and AI applied to QA.

---

## 1. Free hosting (research)

> **Not used.** The owner decided on 2026-12-23 not to deploy the shop (D12). The research stays as the record of the options.

Requirement: a Spring Boot (Java) app with frontend, backend and PostgreSQL connected through a REST API, deployed for free.

| Option | What you get for free | Problems for us |
|---|---|---|
| **Render** (Docker web service) | 750 h/month, automatic deploys from GitHub, no card required | Sleeps after 15 min without traffic (≈1 min to wake up). Tight RAM for the JVM. |
| **Render Postgres** | 1 GB | **Expires after 30 days** → not usable for anything permanent. |
| **Neon** (serverless Postgres) | 1 GB per project, 100 CU-h/month, scales to zero and wakes up in milliseconds | Nothing relevant for a demo. |
| **Supabase** (Postgres) | 500 MB, 2 projects | Pauses after 1 week without use and has to be reactivated by hand. |
| **Koyeb** | 512 MB, 0.1 vCPU, sleeps after 1 h | Very tight for Spring Boot. |
| **Oracle Cloud Always Free** | Arm VM up to 12 GB, always on | More ops work (VM, Docker, TLS) and sign-up requires a card. |
| **Fly.io / Railway** | No real free tier any more (Fly asks for a card; Railway gives $1/month of credit) | Ruled out. |

**Recommendation:** **Render (app in Docker) + Neon (PostgreSQL)**.
- A single service: Spring Boot serves the static frontend and the REST API from the same container. That means one deployment and no CORS.
- Tune the JVM to the free plan's RAM (`-XX:MaxRAMPercentage`, `spring.main.lazy-initialization` if needed) and add `/actuator/health`.
- The deployed environment acts as a **public "staging"** for the demo and for a post-deploy smoke test. The **full nightly regression runs inside GitHub Actions with Docker Compose / Testcontainers**, which is reproducible and does not depend on Render being awake.
- Alternative if you ever want an always-on environment: Oracle Always Free.

GitHub Actions notes:
- The repo is public from day one (D8): unlimited minutes on standard runners, and branch protection and GitHub Pages are available on the free plan.
- `schedule` triggers only run on the default branch, and **GitHub disables them after 60 days without activity in a public repo**. Any commit to `main` resets the counter; if the project goes quiet, re-enable the nightly from the Actions tab.

Sources: [Render, free tiers 2026](https://render.com/articles/platforms-with-a-real-free-tier-for-developers-in-2026.md), [Neon vs Supabase free plan](https://neon.com/guides/neon-vs-supabase-free-plan), [Free Docker hosting 2026 (xCloud)](https://xcloud.host/best-free-docker-hosting/). Check the limits again before deploying, because they change often.

---

## 2. Architecture and repository structure (monorepo)

```
vinyl-shop-qa-showcase/
├── app/                         # Spring Boot (Java 25 LTS, D7; Gradle with Kotlin DSL)
│   ├── src/main/java/...        # controller → service → repository (JPA)
│   ├── src/main/resources/
│   │   ├── db/migration/        # Flyway: schema + catalogue seed data
│   │   └── static/              # Gradle copies the built frontend here
│   └── src/test/java/...        # unit + integration + contract verification (provider)
├── frontend/                    # Framework-free HTML + TypeScript (Vite in vanilla mode), consumes the REST API
│   ├── index.html, record.html, cart.html  # one HTML page per screen (multi-page app, D10)
│   ├── src/api/                 # API client: the only frontend layer that talks to the backend
│   ├── src/**/*.pact.test.ts    # consumer contract tests (Pact JS + Vitest), run by `npm run test:pact`
│   └── pacts/                   # contracts (JSON), committed and verified by the backend (D11)
├── api-tests/                   # REST Assured + JUnit 5 against the running app
├── e2e/                         # Playwright + TypeScript (POM, fixtures)
├── Dockerfile                   # one image for local and CI
├── docker-compose.yml           # app + postgres for local and CI
├── CONSTRAINTS.md               # the quality bar (thresholds and how they are enforced)
├── docs/
│   ├── test-strategy.md         # strategy and pyramid
│   ├── api-conventions.md       # errors, pagination, money, naming
│   ├── openapi.yaml             # committed OpenAPI baseline for the breaking-change check
│   ├── adr/                     # architecture/testing decisions (ADRs)
│   ├── traceability.md          # acceptance criterion → tests per layer
│   ├── bug-log.md               # log of injected bugs and what caught them
│   ├── triage-guide.md          # how a failure is classified
│   ├── ai-in-qa.md              # the project's QA skills (section 7)
│   └── ai-assisted-development.md  # how the project is built: skills, folder board, orchestrator
├── tasks/                       # backlog: Tasks.md board (lanes = folders), plan index, orchestrator state
├── .github/
│   ├── workflows/               # pr.yml, nightly.yml
│   ├── ISSUE_TEMPLATE/          # user story, bug report
│   └── pull_request_template.md
└── .claude/skills/              # AI skills for QA (section 7)
```

- REST API documented with **OpenAPI** (springdoc). The spec is also used to validate responses in the tests.
- Deterministic seed data (Flyway) with records designed for edge cases: accents and ñ (`Camarón`, `Peña`), years on the filter boundaries, the same artist on several labels, stock 0 and stock 1.

---

## 3. Product: features by version

Each feature starts as an **issue with a user story and acceptance criteria** (Gherkin) and is built on a branch with its own PR.

### v1 — basic shop
- Full catalogue with pagination.
- Record detail (artist, title, year, label, style, format, price, stock).
- Combinable filters: year (range), label, style, format.
- Free-text search (title and artist), case- and accent-insensitive.
- Cart: add, remove, change quantity, total.

### v2 — advanced catalogue and cart
- Sorting (price, year, newest) combined with filters and pagination.
- Stock control: you cannot add more than the available stock.
- Discount codes (percentage and fixed amount, expiry date, one per order).

### v3 — users and orders
- Sign-up / login with JWT, `customer` and `admin` roles.
- Checkout: order, stock deduction, shipping costs by country, order history.
- Wishlist.

### v4 — administration and content
- Admin panel: record CRUD (`admin` only).
- Ratings and reviews (1–5 stars, one per user and record).
- New releases and pre-orders.

Each version grows the regression surface. That is the point: new features touch old code (price, stock, search), and the nightly runs have to catch whatever breaks.

---

## 4. Test pyramid

| Layer | Tools | What it covers | When it runs |
|---|---|---|---|
| **Unit** | JUnit 5, Mockito, AssertJ | Business rules: cart total, discounts, rounding, search normalisation (accents), validations | Every PR |
| **Integration (slices)** | `@WebMvcTest` + MockMvc with the service mocked; `@DataJpaTest` + **Testcontainers** (real Postgres) | Controllers (status, validation, serialisation, errors) and queries/filters against real Postgres | Every PR |
| **Service integration** | `@SpringBootTest` + Testcontainers; **WireMock** if an external dependency appears (e.g. shipping calculation) | Service + DB flow without a browser | Every PR |
| **Contract (frontend ↔ API)** | **Pact**: consumer with Pact JS + Vitest in `frontend/`; provider with `pact-jvm` (JUnit 5) in `app/`. Plus validation of the API against its OpenAPI schema | That the API keeps returning exactly what the frontend uses (fields, types, status codes, errors) and that the frontend does not rely on anything the API does not promise. No browser or full environment needed | Every PR |
| **API E2E** | REST Assured + JUnit 5, validation against the OpenAPI schema | Full flows through the API: search → add → checkout, auth and permissions, error codes | PR (smoke) + nightly (full) |
| **UI E2E** | Playwright + TypeScript | Golden paths and critical UI cases. State is prepared through the API, not the UI | PR (`@smoke`) + nightly (`@regression`) |
| **Test quality** | **PIT (mutation testing)**, JaCoCo | Do the unit tests catch real changes in the code? | Nightly |

Principles (to go in `docs/test-strategy.md`):
- Each case is tested at the lowest possible layer. Anything that does not need a browser does not go into UI E2E.
- Cases are not duplicated across layers without a reason; the traceability matrix shows this.
- Tests are independent, use their own data and clean up after themselves (clean environment).
- A test that catches a real bug is never skipped: it stays red until the fix.
- Flaky tests are investigated and logged; retries are there to detect them, not to hide them.

### Contract tests (frontend and API)
The frontend and the API live in the same repo, but they are treated as if they belonged to different teams: the contract is what ties them together, not the fact that they are deployed together.
- **Frontend side (consumer):** every function in the `frontend/src/api/` client has its own Pact test. The test declares the interaction the frontend expects (e.g. `GET /api/records?style=flamenco` → `200` with `content[].title`, `price` as a decimal string, `stock` as an integer, `totalPages`), runs it against the Pact mock server and writes the contract to `frontend/pacts/`. *Matchers* (type and format, not exact values) keep the contract from being brittle.
- **API side (provider):** a `pact-jvm` test in `app/` starts the app (`@SpringBootTest` + Testcontainers) and replays every interaction in the contract. *Provider states* (`"a record with stock 0 exists"`, `"the user is a customer"`) set up the data with the same builders as the integration tests.
- **Against the OpenAPI schema:** the spec generated by springdoc is compared with the version stored in the repo (`docs/openapi.yaml`); a breaking change (removed field, changed type, narrowed enum) fails the PR via `openapi-diff`, and so does any other undeclared change: the baseline is updated on purpose (`./gradlew updateOpenApiBaseline`), never left stale. The REST Assured tests also validate every response against the schema.
- **Example contract cases:** paginated catalogue, record detail, missing record (`404` with the common error format), invalid filters (`400`), cart (add/remove/change quantity), login (`401`), admin endpoint with the `customer` role (`403`).
- **Where contracts are stored:** committed in `frontend/pacts/` (same monorepo, no broker needed; D11). A clean checkout can verify the provider without running the frontend first, and a contract change shows up in the PR diff. `npm run test:pact` regenerates them; the PR pipeline regenerates them and fails if the result differs from the committed files, so a stale contract cannot slip through. Contract tests are a suite of their own (`npm run test:pact` on the consumer side, `./gradlew contractTest` for the whole chain), separate from the unit suites (`npm test`, `./gradlew test`), so each layer reports on its own. If time allows, **PactFlow** (free plan) with `can-i-deploy` in `deploy.yml` to show the full flow; check the plan's limits first.
- What they do **not** cover: business logic or UI behaviour. Those stay in unit and E2E tests; the contract only guarantees that the frontend and the API speak the same language.

### Example E2E cases (Playwright)
Only what needs a browser. Search variants (case, extra spaces, special characters, empty search) and cart rules are covered at integration and unit level; the UI keeps one representative case of each to prove the wiring.
- Golden path: search → filter → add 2 records → change quantity → correct total.
- Search without accents finds the accented record (`camaron` → `Camarón`): the one representative search case.
- Combined filters that return nothing show the empty state; year range boundaries are sent and shown correctly (inclusive).
- Adding a record that is already in the cart shows one line with the quantity increased.
- Cart persists after reloading and across pages.
- Adding more units than the stock shows the error (v2).
- Admin: a `customer` cannot open the panel (v4; the API side is covered by API E2E).

Good practices visible in the code: POM, custom fixtures, role/test-id selectors, no `waitForTimeout`, setup through the API, tags (`@smoke`, `@regression`), parallel execution, traces/video only on failure.

### Documentation inside the code (mandatory at every layer)
The repo has to read as teaching material: anyone who opens it should understand what is tested, what for and why it is tested that way, without having to ask.
- **Header on every test class or file** (Javadoc / TSDoc): pyramid layer, what risk it covers, why it is tested at this layer and not another, and what is mocked and what is real.
- **Comment on every non-obvious test**: the edge case it checks and why it matters (e.g. "upper bound of the year range: inclusive per the acceptance criterion in issue #12").
- **Comments in the configuration**: every GitHub Actions job, the PIT profile, Testcontainers, the Playwright config (retries, parallelism, tags), Allure and the Slack webhook explain what they do and why they are set up that way.
- **Mutation testing specifically**: comments in `build.gradle.kts` explaining what a mutant is, why only `domain` and `service` are mutated, why only unit tests run against the mutants (so services have Mockito unit tests besides their integration tests), and how to read the report; plus its own section in `docs/test-strategy.md`.
- **Decisions go in `docs/adr/`** (e.g. "Testcontainers instead of H2", "fast suite on PRs and full regression at night") and code comments link to the relevant ADR.
- Comments explain the *why*; they do not repeat what the code already says.
- The `review-test-pr` skill also checks that this documentation exists.

---

## 5. Pipelines (GitHub Actions)

| Workflow | Trigger | What it runs |
|---|---|---|
| `pr.yml` | Pull request to `main` | Build, unit, integration (Testcontainers), contracts (Pact consumer → provider verification + `openapi-diff`), API smoke, UI `@smoke`. **Required check for merging (branch protection)** |
| `nightly.yml` | Daily `schedule` (e.g. 02:00 Madrid) + `workflow_dispatch` | Full regression at every layer, PIT, HTML report, Slack notification |

### Which bugs are caught on the PR and which at night
There are both kinds on purpose, because each one shows something different:
- **Caught on the PR (shift-left):** the PR runs the **fast suite** (unit, integration, contract and smoke). If the bug breaks something that suite covers, the PR goes red, the required check blocks the merge and the developer fixes it before merging. The bug never reaches `main`.
- **Caught by the nightly:** the full regression (full API E2E and UI E2E, PIT) is too slow for every PR, as in a real team. The "developer" introduces the bug into existing code, outside what the fast suite and their own tests cover, and does not update any tests. Their PR goes green and is merged. The nightly fails, and that starts the triage flow (section 6).
- This way `bug-log.md` shows both things: how much is saved by catching bugs on the PR, and which risks only the full regression covers.

### Reporting and notifications
- Unified **Allure Report** (Java JUnit + `allure-playwright`) with history and trends, published on **GitHub Pages**. Plus Playwright's native HTML report as an artifact.
- **Real Slack** (free workspace + Incoming Webhook stored as a secret). Message with: ✅/❌ status, branch and commit, tests run / passed / failed / flaky / skipped per layer, duration, links to the report and to the run.
- GitHub Actions **job summary** with the same table.
- Flaky = a test that fails and then passes on retry (Playwright flags it). They are counted separately and issues are opened with the `flaky` label.

---

## 6. Simulating developer bugs

How a bug is prepared, approved, merged, found and fixed is in the [rules for the simulated bugs](docs/simulated-bugs.md).

Each injected bug is a PR that looks normal (a feature or a refactor). Some are caught by the PR's fast suite and others only by the nightly regression (section 5). Examples:

The rule that makes this believable: every rule is tested at the lowest layer that can catch it, so a bug that breaks a single rule is caught on the PR. A bug only reaches the nightly when it lives **between** pieces that are each tested on their own (two features combined, a flow across services, frontend wiring across pages), where only the full regression looks.

| Version | Simulated bug | Layer that catches it | Where | Why there |
|---|---|---|---|---|
| v2 | While adding sorting, the search query is refactored and `unaccent` is only applied to the column, not to the search term (`Camarón` no longer finds "Camarón") | Integration (`RecordSearchTest`, `@DataJpaTest` + Testcontainers) | **PR** | Accent handling lives in PostgreSQL; the search tests from v1 cover it on every PR. Tried on the code of v1 |
| v2 | Discount applied again each time a quantity changes | Unit (tests of the cart) | **PR** | A single business rule, tested in isolation. Not tried yet: the discount does not exist |
| v2 | One value of `sort` is renamed in the API. The backend tests and `docs/openapi.yaml` are updated, the frontend is not and still sends the old value | Contract (provider verification), or a frontend unit test before it | **PR** | The developer updated the backend and its baseline, so only the frontend's side can notice. Not tried yet: `sort` does not exist. The same change to a record format fails in both layers, and the frontend job runs first |
| v2 | The query of a sorted page gets its own list of conditions, and the format is missing in it: a result that is sorted **and** filtered by format shows records of other formats, with the wrong totals | API E2E (full regression) | **Nightly** | No faster test combined an order with the format. Sorting alone and the filter alone still worked. The fix added that test to `RecordSortTest` |
| v2 | A tidy-up of the filter form drops what keeps the sort control right after the Back button: it shows one order and the results have another | UI E2E (regression) | **Nightly** | Only a real browser puts back the old value of a control. Not tried yet: the control does not exist. The same mistake in the filters of today passes the frontend and smoke tests and fails the regression, five times out of five |
| v3 | Rounding of the total with VAT/shipping (float instead of BigDecimal) | Unit | **PR** | A single business rule, tested in isolation |
| v3 | The validation error changes format (the Problem Details `detail` is replaced by a custom `errors: [...]` list) and the frontend stops showing the message | Contract + `openapi-diff` | **PR** | The error shape is part of the contract and of the OpenAPI baseline |
| v3 | Checkout does not deduct stock | API E2E | **Nightly** | The checkout tests assert the order that was created; only the regression flow checks the catalogue stock afterwards |
| v3 | After login, the frontend keeps the anonymous cart id in localStorage instead of the user's cart, so the header shows an empty cart | UI E2E (regression) | **Nightly** | The API merges carts correctly and its tests pass; the bug is client-side state across pages, which needs a browser |
| v4 | The admin delete endpoint is moved to a new controller without the role check (a `customer` can delete records) | API E2E (security/permissions) | **Nightly** | The new controller's slice test mocks security; only the regression calls it with a real `customer` token |
| v4 | A `data-testid`/text change that breaks the test, with no real bug | UI E2E → **classified as a test failure, not a product bug** | **Nightly** | Shows that triage separates product bugs from test bugs |
| — | Deliberately flaky test caused by an order or timing dependency | Flaky detection + fix | **Nightly** | Retries in CI flag it as flaky instead of hiding it |

**The bugs of v2 were chosen again on 2026-12-25** (Task 88), because the tests have grown since this section was written. Three were left out then, and one more in Task 92:

| Bug left out | Why | In its place |
|---|---|---|
| Prices without two decimals | The plan expected the contract to catch it. `RecordControllerTest` checks the decimals in a lower layer | The renamed value of `sort` |
| The filter form stops sending `yearTo` when `yearFrom` is empty | The plan expected only the nightly to catch it. `filters.dom.test.ts` checks it on every PR since Task 47 | The wrong order after Back |
| A record on two pages of a sorted and filtered result, and another one missing | Tried in Task 92: `CatalogueServiceTest` and `RecordSortTest` catch it on every PR | The lost format filter |
| `>=` changed to `>` in the minimum order of a discount | The nightly fails below 80% of killed mutants. On v1 PIT kills 65 of 73 (89%), so one more survivor is in the report but the run stays green. The discount codes also have no minimum order | None |

Flow when the bug is caught on the PR:
1. The `pr.yml` check goes red and blocks the merge.
2. The developer reads the failure (report and job summary), fixes it in the same PR and gets back to green.
3. Entry in `docs/bug-log.md` marked "caught on PR", with the test that stopped it.

Flow after each nightly failure (the one you ran at IriusRisk, now visible):
1. Slack reports the red nightly.
2. Triage: product, test, data, infrastructure or flaky (`docs/triage-guide.md`).
3. Bug issue from the template: expected/actual, steps, data, logs, Playwright trace, possible root cause, version/commit.
4. Linked fix PR. The test that failed is used to validate the fix and goes back to green.
5. Entry in `docs/bug-log.md`: bug, PR that introduced it, test and layer that caught it, where (PR / nightly), time to detection.

`bug-log.md` will probably be the most valuable piece for a technical recruiter: it shows at a glance that every layer of the pyramid earns its place.

---

## 7. AI applied to QA (Claude Code + skills)

Skills in `.claude/skills/`, versioned in the repo and documented:

| Skill | Phase | What it does |
|---|---|---|
| `story-to-test-cases` | Discovery | Generates test cases (positive, negative, boundary) from a user story and proposes the pyramid layer for each one |
| `explore-feature` | Discovery | Uses the Playwright MCP to explore the running UI and suggest missing cases |
| `write-tests` | Development | Writes tests following the repo's conventions (POM, fixtures, tags, setup through the API) |
| `review-test-pr` | Review | Reviews a test PR against a checklist: right layer, no sleeps, robust selectors, independence, no skips |
| `triage-failure` | Failures | Reads the nightly report and logs, classifies the failure and drafts the bug issue |
| `fix-broken-test` | Fixing | Proposes a fix **only if the failure is in the test**. If it is a product bug, it refuses to "fix" the test |

- Supervision is human: no skill merges PRs or closes issues.
- `docs/ai-in-qa.md`: what each skill does, real usage examples, what the AI proposed and what was accepted or rejected.
- `docs/ai-assisted-development.md`: how the project itself is built with Claude Code: the general-purpose skills used and why, the backlog as a folder-based Kanban board (`tasks/board/`), and the `backlog-orchestrator` with its worker and reviewer agents.
- Optional: Claude Code in GitHub Actions so that `triage-failure` comments automatically on a failed nightly run (it has an API cost; decide later).

---

## 8. "Like a real company" workflow

- Issues with user stories and acceptance criteria; board in GitHub Projects (Backlog → In progress → In review → Done).
- Feature/test branches, PRs from a template (what changes, how it was tested, affected layers), conventional commits.
- Branch protection: `main` only through PRs and with the `pr.yml` check green ✔️.
- Dependabot for dependencies.
- Tagged releases (`v1.0.0`, `v2.0.0`…) with a changelog.

---

## 9. Implementation phases

1. **Phase 0, foundation:** public repo (D8), Spring Boot skeleton, Postgres in Docker Compose, Flyway, `pr.yml` with a build and one test. Multi-project Gradle (`app`, `api-tests`) + frontend build integrated into Gradle. `test-strategy.md` v1.
2. **Phase 1, v1 + tests:** v1 features with their full pyramid, Playwright project, API tests, contract tests (Pact consumer/provider + `openapi-diff`), nightly, Allure on Pages, Slack. Everything green.
3. **Phase 2, deployment:** dropped (D12). The README shows screenshots of the shop running locally instead.
4. **Phase 3, AI skills:** the six skills, used from here on.
5. **Phases 4–6, v2/v3/v4:** new features + injected bugs + triage + fixes + bug log.
6. **Phase 7, publication:** final README, a last audit for secrets in the history (the repo is public from day one), tagged release, link it from the CV and a LinkedIn post.

---

## 10. Project write-up draft (README)

### Vinyl Shop — QA Automation showcase

**What this is.** A small online record shop (Spring Boot, PostgreSQL, REST API, web frontend) built as a playground for a complete, realistic quality engineering setup. The shop is intentionally simple. The testing around it is not.

**Why it exists.** To show how I approach quality as a QA Automation Engineer: choosing the right test layer for each risk, building reliable automation across the stack, running it in CI with scheduled regression, and turning failures into actionable information for developers.

**What it demonstrates**
- **A defined test pyramid**, in docs and in code: unit tests, Spring slice tests, integration tests with Testcontainers, consumer-driven contract tests between the frontend and the API (Pact, plus OpenAPI breaking-change checks), API end-to-end tests with REST Assured, and UI end-to-end tests with Playwright + TypeScript for golden paths and critical edge cases.
- **CI/CD with GitHub Actions**: a fast PR pipeline required for merging and a nightly full regression.
- **Reporting**: a unified Allure report with history on GitHub Pages, plus Slack notifications with totals, failures and flaky tests.
- **A simulated real team**: features ship in versions (v1–v4), and some PRs intentionally introduce bugs without updating tests. Some are blocked by the fast PR suite before merging; others slip through and the nightly regression catches them, each failure is triaged, reported and fixed. Every case is recorded in the [bug log](docs/bug-log.md).
- **AI in the QA workflow**: Claude Code skills for test discovery, test writing, test review, failure triage and test fixing, always with human review.

**Architecture.** One Spring Boot service exposes a REST API (documented with OpenAPI) and serves the frontend. Data lives in PostgreSQL with Flyway migrations and deterministic seed data. It runs locally and in CI with Docker Compose.

**Test strategy.** See [docs/test-strategy.md](docs/test-strategy.md).

**Running it locally.** `docker compose up`, then `./gradlew check` for the Java tests and `npx playwright test` in `e2e/`.

---

## 11. Suggestions to improve it before starting

Ordered by their impact on how a recruiter or technical hiring manager will see you:

1. **Some bugs being caught on the PR and others at night has to be believable.** I suggest separating the fast suite (PR) from the full regression (nightly), as in section 5, and having the table in section 6 state where each bug is caught. Without that separation, everything would be caught on the PR and the nightly story would not hold up.
2. **`bug-log.md` as the centrepiece.** A table that proves the value of each layer is worth more than many lines of code. I would add "time to detection", "layer that caught it" and "where" (PR or nightly).
3. **Mutation testing (PIT).** It shows that the unit tests catch real changes and do not just raise coverage. It is a clear seniority signal and costs little.
4. **Testcontainers instead of H2.** Integration tests against real Postgres avoid false positives (e.g. the `unaccent` used by accent-insensitive search does not behave the same in H2).
5. **Documented triage (`triage-guide.md`) and a bug template.** This is your real strength from IriusRisk (nightlies + daily review + rich tickets); in the repo it should be as visible as the code.
6. **Traceability matrix** from acceptance criterion → tests per layer. If it suits you, you can move the cases into **Qase** (you used it at IriusRisk; check whether its free plan supports the Playwright reporter).
7. **Do not oversize it.** Better a polished v1 + v2 published early than a half-finished v4. The repo is already public, so the milestone to aim for is a finished v2 (with two or three injected bugs in the bug log) before announcing it, and iterating in public from there.
8. **Small non-functional extras**, only if there is time left: accessibility with `@axe-core/playwright` on the main pages and a performance smoke test with k6. I would not sell them as a speciality.
9. **Contract testing:** already in the plan (decision D6). Since Pact is something you are learning, the README and the CV should say so, with an ADR explaining why Pact in addition to OpenAPI.
10. **Watch the Git history.** The repo is public from the first push, so there must never be a secret (such as the Slack webhook) in any commit. Everything in GitHub Secrets from the first commit, with GitHub secret scanning and push protection switched on (Task 14a).

## 12. Decisions made (2026-12-12)

- **D1. Frontend:** framework-free HTML + TypeScript in `frontend/`, built with Vite (vanilla mode) and served as static files by Spring Boot. It only consumes the REST API.
- **D2. Build:** Gradle (Kotlin DSL, `./gradlew` wrapper). Mutation testing with PIT's Gradle plugin (`info.solidsoft.pitest`) instead of the Maven one.
- **D3. Repo name:** `vinyl-shop-qa-showcase`.
- **D4. Language:** English for everything (code, comments, documentation, issues, PRs and commits).
- **D5. Slack:** real, with a free workspace and an Incoming Webhook stored in GitHub Secrets.
- **D6. Contract tests (2026-12-14):** consumer-driven contracts between the frontend and the API with Pact (Pact JS + Vitest on the frontend, `pact-jvm` on the backend) and detection of breaking changes in the OpenAPI schema with `openapi-diff`. They run on every PR. Contracts live in the repo at first; PactFlow + `can-i-deploy` as an optional extra.
- **D7. Java (2026-12-15):** **Java 25 LTS**. It is the latest long-term-support release, supported by the whole toolchain (Gradle, Spring Boot, Testcontainers, PIT, JaCoCo, the `eclipse-temurin` runtime image), and stays supported for years, whereas a non-LTS release such as Java 27 is only supported for six months. The project moves to the next LTS when it comes out and the toolchain supports it. Recorded in ADR 0006.
- **D8. Repository (2026-12-15):** public from day one at `github.com/CarlosOlles/vinyl-shop-qa-showcase`, MIT licence, created by the owner. Branch protection, GitHub Pages and unlimited Actions minutes are therefore available on the free plan.
- **D9. Empty search (2026-12-15):** an empty or blank search term returns the whole catalogue (still combinable with filters and pagination).
- **D10. Frontend pages (2026-12-15):** a multi-page app: one HTML file per screen (`index.html` catalogue, `record.html?id=…` detail, `cart.html` cart), with state in the query string. No client-side router and no server fallback: every URL is a real static file Spring Boot already serves, reloads and deep links work, and Playwright navigates real URLs. Shared code (API client, header with the cart count) is a TypeScript module imported by each page. See ADR 0005.
- **D11. Contract files (2026-12-15):** Pact files are committed in `frontend/pacts/` and the PR pipeline fails if regenerating them changes anything. Contract tests are their own suite, separate from unit tests on both sides.
- **D12. No deployment (2026-12-23):** the shop is not hosted. Phase 2 (Render + Neon, `deploy.yml`, post-deploy smoke) is dropped, and the README shows screenshots of the shop running locally in Docker. The test report stays public on GitHub Pages. The next phase is Phase 3.
