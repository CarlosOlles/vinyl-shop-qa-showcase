# Implementation Plan: Vinyl Shop QA showcase — Phases 0 to 2

## Overview
Build the foundation (Phase 0) and the v1 shop with its full test pyramid, CI pipelines and reporting (Phase 1), as described in [`vinyl-shop-qa-showcase-plan.md`](../vinyl-shop-qa-showcase-plan.md). Then deploy it (Phase 2). Phases 3–7 (AI skills, v2–v4 with injected bugs, publication) are planned in that document and will be broken down into tasks when Phase 2 is done.

## Architecture Decisions
- One Spring Boot service serves the REST API and the built frontend: one deployable, no CORS (ADR 0003).
- The frontend is a multi-page app: one HTML file per screen, state in the query string, no client-side router and no server fallback (D10, ADR 0005).
- PostgreSQL everywhere, including tests (Testcontainers instead of H2), because search relies on `unaccent` (ADR 0001).
- The API's shared rules (Problem Details errors, pagination envelope, prices as decimal strings) are fixed in Task 15, before any endpoint, because Pact contracts and the OpenAPI baseline freeze them.
- The v1 cart is anonymous and server-side, identified by a random UUID that the frontend keeps in localStorage. This keeps cart rules testable at API level and survives reloads. In v3 it gets attached to the logged-in user. Stock is not checked in v1 (stock control is v2).
- An empty search returns the whole catalogue (D9).
- Services have Mockito unit tests besides their integration tests, because PIT mutates `domain` and `service` using unit tests only (Tasks 17, 22, 33).
- Pagination is zero-based in the API and one-based in the page URL (Tasks 15, 24).
- The committed OpenAPI baseline fails the build on any difference, like the pacts; `./gradlew updateOpenApiBaseline` updates it on purpose (Task 23).
- **Flyway versions are assigned in the cards** so parallel tasks never collide: V1 baseline with the `unaccent` extension (04), V2 `record` table and V3 seed (16), V4 cart (21). A task that needs an unplanned migration takes the next free number when its PR is rebased onto `main`.
- **Contract files are committed** in `frontend/pacts/` and contract tests are their own suite on both sides (D11): `npm test` and `./gradlew test` are unit/integration only; `npm run test:pact` and `./gradlew contractTest` are the contract layer.
- **Branches and PRs from the second commit on.** The repo already exists on GitHub (public, MIT, created by the owner; D8). Only the bootstrap commit (Task 01) goes to `main` directly; every later task is its own branch (`<type>/<ID>-<slug>`, e.g. `feat/17-catalogue-pagination`) and squash-merged PR. Branch protection with the `pr-gate` job as the required check starts at 14b, as soon as that check exists (Task 10).
- Fast suite on every PR, full regression at night (ADR 0002). API and UI E2E tests run against the Docker Compose stack in CI, not against Render.
- **Render runs a published image** (Phase 2): `deploy.yml` builds the image once, publishes it to GHCR with the commit as its tag, and tells Render to run it. Render does not build. Going back is deploying an earlier tag. Task 58 records it in ADR 0009.
- **The deploy waits for its own commit** before the smoke tests, because Render serves the old version until the new one is healthy (Tasks 57 and 60).
- **The deployed shop gets only the smoke tests.** The nightly regression stays on the Compose stack, and nothing pings the shop to keep it awake.
- Decisions D1–D11 in the plan document apply.

## Task List

Tasks live on the Tasks.md board in [`tasks/board/`](board/) (see [`tasks/README.md`](README.md)). This is the ordered index. Checkpoints are verification tasks that end in owner sign-off; the tasks after each one depend on it.

### Phase 0: Foundation
- [ ] 01 Bootstrap the repository *(owner confirms the push)*
- [ ] 14a Configure the GitHub repository *(owner confirms; child of 14)*
- [ ] 02 Gradle multi-project skeleton
- [ ] 03 Spring Boot application skeleton
- [ ] 04 Local PostgreSQL and Flyway baseline
- [ ] 05 First integration test with Testcontainers
- [ ] C1 Checkpoint: backend foundation *(owner sign-off)*
- [ ] 06 Frontend scaffold with Vite and Vitest
- [ ] 07 Frontend build integrated into Gradle
- [ ] 08 Container image and full Compose stack
- [ ] 09 API tests module skeleton
- [ ] 10 PR pipeline v0
- [ ] 14b Protect main with the PR check *(owner confirms; child of 14)*
- [ ] 11 GitHub collaboration templates
- [ ] 39 v1 user stories as GitHub issues *(owner confirms)*
- [ ] 12 Test strategy v1 and first ADRs
- [ ] 13 Quality bar in CONSTRAINTS.md *(needs the owner)*
- [ ] 14 GitHub repository setup *(parent of 14a and 14b; closed by aggregate review)*
- [ ] C2 Checkpoint: Phase 0 complete *(owner sign-off)*

### Phase 1: v1 shop and full pyramid
- [ ] 40 Pages over HTTP smoke on the running stack *(C2 follow-up)*
- [ ] 41 Test strategy names JUnit 6 *(C2 follow-up)*
- [ ] 42 Warm the Gradle CI cache from main *(C2 follow-up)*
- [ ] 15 API conventions and common error format
- [ ] 16 Catalogue data model and seed data
- [ ] 17 Catalogue list endpoint with pagination
- [ ] 18 Record detail endpoint
- [ ] 19 Combinable catalogue filters
- [ ] 20 Accent- and case-insensitive search
- [ ] C3 Checkpoint: catalogue API *(owner sign-off)*
- [ ] 21 Cart domain and persistence
- [ ] 22 Cart API endpoints
- [ ] 23 OpenAPI baseline and breaking-change check
- [ ] 24 Frontend API client and catalogue page
- [ ] 25 Frontend record detail page
- [ ] 26 Frontend filters and search
- [ ] 27 Frontend cart
- [ ] 45 Cart is never served from the browser cache *(bug found at C4)*
- [ ] C4 Checkpoint: v1 feature complete *(owner sign-off)*
- [ ] 28 Pact consumer tests for the API client
- [ ] 29 Pact provider verification
- [ ] 46 Error instance is a path in the OpenAPI spec *(bug found by 30, before it)*
- [ ] 30 API E2E suite with REST Assured
- [ ] 31 Playwright project setup
- [ ] 32 Playwright regression cases
- [ ] 33 Mutation testing and coverage
- [ ] 47 Frontend coverage with an emulated DOM *(split from 33 by the owner, before C5)*
- [ ] C5 Checkpoint: full pyramid *(owner sign-off)*
- [ ] 34 PR pipeline v1
- [ ] 35 Nightly regression pipeline
- [ ] 36 Allure report on GitHub Pages *(owner enables Pages)*
- [ ] 37 Slack notifications *(needs the owner)*
- [ ] 38 Traceability, triage guide and bug log
- [ ] 43 Test pyramid report per layer *(owner request, LOW; after 34 and 35, not a C6 prerequisite)*
- [ ] 48 Close the traceability gaps *(found by 38, LOW; not a C6 prerequisite)*
- [ ] 49 Send the Gradle dependencies to GitHub *(found after 34; not a C6 prerequisite)*
- [ ] 50 Fix the lower-severity dependency alerts *(found by 49, LOW; not a C6 prerequisite)*
- [ ] 51 Fail on every disabled JUnit test *(found by the review of 43; not a C6 prerequisite)*
- [ ] 52 Show the pyramid, the pipelines and the report in the README *(owner request; not a C6 prerequisite)*
- [ ] 53 Check when the nightly really starts *(found by C6, LOW; not a C6 prerequisite)*
- [ ] 54 Check the traceability references automatically *(found by C6, LOW; not a C6 prerequisite)*
- [ ] 55 Show the Slack messages in the README *(owner request; not a C6 prerequisite)*
- [ ] 44 Fix backtracking regex in the Postgres version test *(SonarCloud bugfix, LOW; no dependencies, not a C6 prerequisite)*
- [ ] 56 Improve the test reports landing page *(owner request, LOW; not a C6 prerequisite)*
- [ ] C6 Checkpoint: Phase 1 complete *(owner sign-off)*

### Phase 2: Deployment
- [ ] 57 The app says which commit it runs
- [ ] 58 Publish the app image from main *(owner makes the package public)*
- [ ] 59 Create the Neon database and the Render service *(owner creates the accounts and enters the credentials)*
- [ ] 60 Deploy every change and smoke test it *(owner saves the deploy hook)*
- [ ] 61 Roll back a deployment *(owner agrees to the rehearsal)*
- [ ] 62 Measure memory and wake-up time on Render
- [ ] 63 Show the live shop in the documents
- [ ] C7 Checkpoint: Phase 2 complete *(owner sign-off)*
- [ ] 64 Release v1.0.0 *(owner confirms)*

### Gates
| Checkpoint | Waits for | Blocks |
|---|---|---|
| C1 | 01–05 | 07 (and everything built on it) |
| C2 | C1, 06–13, 14, 39 | 15, 16 |
| C3 | 15–20 | 21, 24 |
| C4 | C3, 21–27, 45 | 28, 30, 31, 33 |
| C5 | C4, 28–33, 47 | 34, 38 |
| C6 | C5, 34–38 | 57, 58 |
| C7 | C6, 57–63 | 64, Phase 3 |

### Parallelization
- After 01 and 14a: tracks **02→05** (backend), **06** (frontend), **11→39**, **12**, **13** can run in parallel.
- After C2: 15 and 16 in parallel, with the C2 follow-ups 40, 41 and 42 (independent of each other and of 15–20; 42 and Task 34 both edit `pr.yml`, so serialise them); then backend features (17–20) are mostly sequential because they share the record controller and service.
- After C3: the cart backend (21→22, then 23 once 18, 20 and 22 are in) and the frontend pages (24→25→26) run in parallel; 27 joins them, serialised with 26 because both edit the catalogue page.
- After C4: 28→29, 30, 31→32 and 33 run in parallel.
- Phase 2 is a chain: 57→58→59→60. Then 61 and 62 run in parallel, and 63 closes it.

## Risks and Mitigations
| Risk | Impact | Mitigation |
|---|---|---|
| Library versions in the plan are out of date (Spring Boot, Pact, Testcontainers APIs change) | Medium | Check official docs at the start of each task (`source-driven-development`); pin versions in the version catalog. |
| Testcontainers and Docker on Windows (Docker Desktop must be running) | Medium | Document the requirement; CI on Ubuntu runners is the reference environment. |
| Committed pacts drift from the frontend client | Medium | The PR pipeline regenerates them and fails on any difference (Task 34). |
| Secrets leaking into a public repo | High | `.env` ignored from the first commit, secret scanning and push protection on (14a), secrets only in GitHub Secrets. |
| Nightly disabled after 60 days without activity (public repo) | Low | Documented in `nightly.yml`; re-enable from the Actions tab. |
| API conventions change after contracts exist | High | Settle them in Task 15 and review with the owner at checkpoint C3. |
| Scope creep in Phase 1 | Medium | Plan suggestion 7: polish v1 before adding anything; extras (a11y, k6, PactFlow) stay out of Phase 1. |
| A Phase 1 library (Pact, openapi-diff, the OpenAPI validator) turns out incompatible with Java 25 or the Spring Boot version late | Medium | Task 02 checks the whole Phase 1 toolchain up front. |
| Branch protection requires PRs to be up to date, so parallel PRs are rebased and re-run after every merge (no merge queue on a user-owned repo) | Low | Accepted as the cost of a strict gate; Task 34 orders cheap layers first to keep `pr.yml` fast. |
| Free limits of Render or Neon change, or run out | Medium | Task 59 checks them again before creating anything; the shop is a demo, and no test before the merge depends on it. |
| The app does not fit in 512 MB on the real server | Medium | Compose has had the same limit since Task 08; Task 59 shows it at the first deploy and Task 62 measures it. |
| A migration works on the new version but breaks the one before, so there is no way back | Medium | Task 61 writes the rule: each migration works with the previous version. |

## Resolved Questions (2026-12-15)
- **Java version:** Java 25 LTS (D7).
- **Repository and license:** created by the owner, public, MIT (D8).
- **Empty search:** returns the whole catalogue (D9).
- **Frontend routing:** multi-page app (D10).
- **Pact files:** committed, with a drift check in CI (D11).
