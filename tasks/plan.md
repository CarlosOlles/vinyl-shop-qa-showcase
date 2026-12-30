# Implementation Plan: Vinyl Shop QA showcase — Phases 0, 1, 3, 4 and 5

## Overview
Build the foundation (Phase 0), the v1 shop with its full test pyramid, CI pipelines and reporting (Phase 1), the six AI skills for QA work (Phase 3), v2 with its first simulated bugs (Phase 4), and v3 with accounts and orders (Phase 5), as described in [`vinyl-shop-qa-showcase-plan.md`](../vinyl-shop-qa-showcase-plan.md). Phase 2 (deployment) was dropped by the owner on 2026-12-23 (D12). Phases 6 and 7 (v4 with injected bugs, publication) are planned in that document and are not broken down into tasks yet.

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
- Fast suite on every PR, full regression at night (ADR 0002). API and UI E2E tests run against the Docker Compose stack in CI.
- **The QA skills point to the project's documents instead of copying their rules** (Task 59), so a rule changes in one place. They propose and a person decides: none of them merges a pull request or writes to an issue.
- **Every QA skill is evaluated on real material of this repository** (stories, merged pull requests, failed runs) before it lands, and `docs/ai-in-qa.md` also shows what it got wrong. Failures made for an evaluation stay in throwaway worktrees and are not injected bugs.
- Decisions D1–D12 in the plan document apply.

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
- [x] 53 Check when the nightly really starts *(found by C6, LOW; not a C6 prerequisite)*
- [ ] 54 Check the traceability references automatically *(found by C6, LOW; not a C6 prerequisite)*
- [ ] 55 Show the Slack messages in the README *(owner request; not a C6 prerequisite)*
- [ ] 44 Fix backtracking regex in the Postgres version test *(SonarCloud bugfix, LOW; no dependencies, not a C6 prerequisite)*
- [x] 56 Improve the test reports landing page *(owner request, LOW; not a C6 prerequisite)*
- [ ] C6 Checkpoint: Phase 1 complete *(owner sign-off)*
- [x] 57 Show the shop in the README *(owner request, instead of Phase 2)*
- [x] 58 Remove the deployment from the code comments *(found by 57, LOW)*

### Phase 3: AI skills for QA
- [x] 59 Conventions for the QA skills
- [x] 60 Skill story-to-test-cases
- [x] 64 Skill triage-failure
- [x] 63 Skill review-test-pr
- [x] 61 Skill explore-feature with the Playwright MCP *(the owner approves the MCP server)*
- [x] 62 Skill write-tests
- [x] 65 Skill fix-broken-test
- [x] 66 Use the QA skills from here on
- [x] 67 Special characters in search and filters *(bugfix, LOW; found by 61, not a C7 prerequisite)*
- [x] 68 Cart is right when the connection fails *(bugfix, MEDIUM; found by 61, not a C7 prerequisite)*
- [x] 69 Quantity label next to its field on a phone *(bugfix, LOW; found by 61, not a C7 prerequisite)*
- [x] 70 Missing backend tests found by the skills *(LOW; found by 60 and 62, not a C7 prerequisite)*
- [x] 71 Missing frontend tests found by the skills *(LOW; found by 60 and 61, not a C7 prerequisite)*
- [x] 72 Tests and headers that say less than they should *(LOW; found by 63, not a C7 prerequisite)*
- [x] 73 Regenerate the pact when pact-js is updated *(LOW; found by 64, not a C7 prerequisite)*
- [x] 74 Deny the connectors in explore-feature *(LOW; found by C7, not a C7 prerequisite)*
- [x] 75 Cart count is right after leaving the page quickly *(MEDIUM; found by 68, not a C7 prerequisite)*
- [x] 76 Test the message of a refused cart change *(LOW; found by 68, not a C7 prerequisite)*
- [x] 77 Pin the limit of the cart wait *(LOW; found by 75, not a C7 prerequisite)*
- [x] C7 Checkpoint: Phase 3 complete *(owner sign-off)*

### Phase 4: v2 and the first simulated bugs
*Agreed with the owner on 2026-12-25, with the answers to the [questions of Phase 4](#questions-of-phase-4).*

- [x] 78 User stories of v2 *(owner approves the issues)*
- [x] 79 API conventions for v2 *(owner approves the rules)*
- [x] 80 Release v1.0.0 *(owner confirms the release)*
- [x] 81 Sort the catalogue in the API
- [x] 82 Sort control on the catalogue page
- [x] 83 Refuse more copies than the stock
- [x] 84 Show the stock limit in the shop
- [x] C8 Checkpoint: sorting and stock *(owner sign-off)*
- [x] 85 Discount codes: schema and rules
- [x] 86 Apply a discount code through the API
- [x] 87 Discount code on the cart page
- [x] C9 Checkpoint: v2 feature complete *(owner sign-off)*
- [x] 88 Rules for the simulated bugs
- [x] 89 Simulated bug: accents in the search *(caught on the pull request)*
- [x] 90 Simulated bug: discount applied twice *(caught on the pull request)*
- [x] 91 Simulated bug: renamed order value *(caught on the pull request)*
- [x] 92 Simulated bug: format filter lost in a sorted page *(caught by the nightly; owner confirms the merge)*
- [x] 93 Triage and fix the lost format filter *(owner confirms the issue)*
- [x] 94 Simulated bug: wrong order shown after Back *(caught by the nightly; owner confirms the merge)*
- [x] 95 Triage and fix the order after Back *(owner confirms the issue)*
- [x] 96 Show v2 and the bug log in the README
- [x] C10 Checkpoint: Phase 4 complete *(owner sign-off)*
- [x] 97 Release v2.0.0 *(owner confirms the release)*
- [x] 98 Catalogue fits a narrow screen with large text *(LOW; found by C7, not a C8 prerequisite)*
- [x] 99 Back returns to the same place in the catalogue *(LOW; found by C7, not a C8 prerequisite)*
- [x] 100 Missing search tests found at C7 *(LOW; found by C7, not a C8 prerequisite)*
- [x] 101 Missing page tests found at C7 *(LOW; found by C7, not a C8 prerequisite)*
- [x] 102 Discount code: length limit and API example *(MEDIUM; found by 86, before C9)*
- [x] 103 README with the features and numbers of v2 *(HIGH; asked by the owner, before 92)*
- [x] 104 README story of a bug that the nightly found *(HIGH; asked by the owner, after 93 and before 94)*
- [x] 105 Slack message tries again after a timeout *(HIGH; asked by the owner, before 97)*
- [x] 106 README with the current numbers and Slack messages *(HIGH; asked by the owner, before 97)*
- [ ] 107 Nightly at 00:45 Madrid time *(MEDIUM; asked by the owner)*
- [ ] 108 Narrow screen tests pass with a visible browser *(MEDIUM; found by the owner)*
- [ ] 133 SonarCloud sees the tests of CartTest *(MEDIUM; found by SonarCloud, asked by the owner)*

### Phase 5: v3, accounts and orders
*Agreed with the owner on 2026-12-28, with the answers to the [questions of Phase 5](#questions-of-phase-5).*

- [x] 109 User stories of v3 *(owner approves the issues)*
- [x] 110 API conventions for v3 *(owner approves the rules)*
- [ ] 111 Add Spring Security without changing the shop
- [ ] 112 Create an account through the API
- [ ] 113 Log in and log out through the API
- [ ] 114 The cart of a customer
- [ ] 115 Sign-up and login pages
- [ ] 116 The cart follows the customer in the browser
- [ ] C11 Checkpoint: accounts and carts *(owner sign-off)*
- [ ] 117 Shipping costs and the amounts of an order
- [ ] 118 Place an order through the API
- [ ] 119 Read the orders through the API
- [ ] 120 Order pages
- [ ] 121 Checkout page
- [ ] 122 Wishlist through the API
- [ ] 123 Wishlist in the shop
- [ ] C12 Checkpoint: v3 feature complete *(owner sign-off)*
- [ ] 124 Choose the simulated bugs of v3 *(owner chooses)*
- [ ] 125 Simulated bug: rounding of the order total *(caught on the pull request)*
- [ ] 126 Simulated bug: new format of the validation error *(caught on the pull request)*
- [ ] 127 Simulated bug: first bug of v3 for the nightly *(owner confirms the merge)*
- [ ] 128 Triage and fix the first nightly bug of v3 *(owner confirms the issue)*
- [ ] 129 Simulated bug: second bug of v3 for the nightly *(owner confirms the merge)*
- [ ] 130 Triage and fix the second nightly bug of v3 *(owner confirms the issue)*
- [ ] 131 Show v3 in the README and the changelog
- [ ] C13 Checkpoint: Phase 5 complete *(owner sign-off)*
- [ ] 132 Release v3.0.0 *(owner confirms the release)*

### Gates
| Checkpoint | Waits for | Blocks |
|---|---|---|
| C1 | 01–05 | 07 (and everything built on it) |
| C2 | C1, 06–13, 14, 39 | 15, 16 |
| C3 | 15–20 | 21, 24 |
| C4 | C3, 21–27, 45 | 28, 30, 31, 33 |
| C5 | C4, 28–33, 47 | 34, 38 |
| C6 | C5, 34–38 | 59 (and all of Phase 3) |
| C7 | 59–66 | 78, 80, 88 (and all of Phase 4) |
| C8 | 80–84 | 85 |
| C9 | C8, 85–87 | 89, 90, 91 |
| C10 | C9, 78, 79, 88–96, 104 | 97, 109 (and all of Phase 5) |
| C11 | 109–116 | 117, 122 |
| C12 | C11, 117–123 | 124 |
| C13 | C12, 124–131 | 132 |

### Parallelization
- After 01 and 14a: tracks **02→05** (backend), **06** (frontend), **11→39**, **12**, **13** can run in parallel.
- After C2: 15 and 16 in parallel, with the C2 follow-ups 40, 41 and 42 (independent of each other and of 15–20; 42 and Task 34 both edit `pr.yml`, so serialise them); then backend features (17–20) are mostly sequential because they share the record controller and service.
- After C3: the cart backend (21→22, then 23 once 18, 20 and 22 are in) and the frontend pages (24→25→26) run in parallel; 27 joins them, serialised with 26 because both edit the catalogue page.
- After C4: 28→29, 30, 31→32 and 33 run in parallel.
- After 59: 60→62, 61, 63 and 64→65 run in parallel, each in its own worktree. They share `docs/ai-in-qa.md`: this is the one exception to "no two agents edit the same file at the same time", because each task has its own copy of the file and edits only its skill's section, which Task 59 creates. The branches still merge one at a time. 66 joins them.
- 67 to 74 do not depend on each other. Two pairs edit the same files, so they cannot run at the same time: 68 and 69 (the cart page and `cart.spec.ts`), and 71 and 72 (two test files). 67, 68, 70 and 71 also edit `docs/traceability.md`: each has its own copy, changes only the rows of its tests and, before merging, corrects the summary table with `traceability-check.mjs`.
- 75 and 76 can run at the same time, each in its own worktree. Both edit the rows of story #12 in `docs/traceability.md`: 76 merges first, and 75 then corrects the summary table.
- After C7: 78→79, 80 and 88 run in parallel. 80 merges before 81 and 83, which change how the shop behaves.
- After 79: 81→82 and 83→84 run in parallel. Both sides edit `docs/openapi.yaml`, `docs/api-conventions.md`, `docs/traceability.md` and the pacts: the second one to merge generates them again.
- 98 and 99 edit the same browser test file, and 82 and 84 change the same pages: they run one after another. 100 goes before 81, and 101 before 82.
- 85→86→87 is a chain, because all three change the cart.
- 89, 90 and 91 can run at the same time, but merge one at a time. 92→93→94→95 is a chain: only one known bug is in `main` at any moment, so a red nightly has one cause.
- 109→116 is a chain: each task needs the one before, and most of them change the security configuration or the cart.
- After C11: 117→118→119→120→121 and 122 run in parallel. Both sides edit `docs/openapi.yaml`, `docs/api-conventions.md` and `docs/traceability.md` and add a migration: the second one to merge generates or numbers them again. 123 waits for both.
- After 124: 125 and 126 can run at the same time, but merge one at a time. 127→128→129→130 is a chain, for the same reason as in Phase 4.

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
| A QA skill only looks good because its author evaluates it on cases they know | Medium | Evaluate in a fresh context that is not told the answer, compare with the same request without the skill, and run each one on a new case at C7. |
| The Playwright MCP needs the owner's approval and a new session | Low | Only Task 61 depends on it; the rest of Phase 3 goes on (66 and C7 wait). |
| Branch protection requires PRs to be up to date, so parallel PRs are rebased and re-run after every merge (no merge queue on a user-owned repo) | Low | Accepted as the cost of a strict gate; Task 34 orders cheap layers first to keep `pr.yml` fast. |
| A simulated bug stays in `main` longer than planned | High | One at a time, with the owner's yes, and nothing else merges until its fix. C10 tries every one again. |
| A test is left out so that a simulated bug can get through | High | Task 88 forbids it. If a fast test catches the bug, the bug is changed and not the test. |
| Spring Security changes pages, headers or errors that already work | High | Task 111 adds it alone, with everything open, and compares the headers before and after. |
| A mistake in the login exposes the cart or the orders of another customer | High | Rules and ADR first (110), tests of access on every endpoint, and a security review at C11. The shop is not deployed and only holds invented data. |
| Orders use up the stock of the stack that the tests share | Medium | Task 118 gives each test its own records and runs the suites twice in a row. |
| Phase 5 is the largest one so far and stays half finished | Medium | C11 leaves a complete shop with accounts. The wishlist (122, 123) can be dropped without touching the rest. |

## Questions of Phase 4

The owner accepted every recommended answer on 2026-12-25. For question 10, each merge still needs its own yes.

| # | Question | Answer | Cards |
|---|---|---|---|
| 1 | Which orders does the shop offer? | Price and year in both directions, and newest first. "Newest" means the last one added to the shop, not the release year | 78, 79, 81, 82 |
| 2 | What does the API answer when there is not enough stock? | 409 Conflict with the number of copies there are. The request is valid; the state of the shop refuses it | 79, 83, 84 |
| 3 | Does a cart reserve its copies? | No. Two carts can hold the last copy until v3 has orders | 83 |
| 4 | What happens to a cart that already holds more than the stock? | It can be read, lowered and emptied, but not raised | 83 |
| 5 | What does a second discount code do? | It replaces the first one | 79, 86 |
| 6 | What happens when a code expires inside a cart? | It stays visible, lowers nothing, and the cart says so | 79, 86, 87 |
| 7 | How is a code written? | Capital letters and surrounding spaces do not matter. The last day is included, in Madrid time | 79, 85, 86 |
| 8 | Does a code need a minimum order? | No. The plan only names it for one bug, which is left out (question 9) | 85, 88 |
| 9 | Which bugs are simulated? | Five: three stopped on the pull request (accents, double discount, renamed order value) and two that reach the nightly (format filter lost in a sorted page, which took the place of a repeated record in Task 92, and order after Back). Two bugs of the plan would be caught earlier than it says and are replaced, and the one of the minimum order would not turn the nightly red. Task 88 has the reasons | 88 to 95 |
| 10 | May a known bug be merged into the public `main`? | Yes, for 92 and 94, one at a time and with the owner's yes for each one | 88, 92, 94 |

## Questions of Phase 5

The owner accepted every recommended answer on 2026-12-28. For question 13, each merge still needs its own yes.

| # | Question | Answer | Cards |
|---|---|---|---|
| 1 | Can somebody buy without an account? | No. Looking around and filling the cart stay open to everybody, and the checkout asks for a login | 109, 118, 121 |
| 2 | Where does the browser keep the login, and for how long? | In a cookie that scripts cannot read, for 2 hours, without renewal. Keeping it in `localStorage` is simpler, but any script of the page could read it | 110, 113 |
| 3 | What does an account need? | An email and a password of 12 to 64 characters, without accents, `ñ` or emojis (added by the owner in Task 110). No email is sent, so there is no confirmation and no "forgot my password". There is no limit of failed logins either. The documents name these limits | 109, 112 |
| 4 | Is there an administrator in v3? | Only the role exists. The first administrator arrives in v4, with something to administrate | 110, 112 |
| 5 | What happens to the anonymous cart after logging in? | It is joined with the cart of the account. Copies of the same record are added up, but not above the stock. The discount code of the account's cart stays. If it has none, or it has expired, the other one is used. The expired code is an exception that the owner accepted with the stories (Task 109) | 109, 114, 116 |
| 6 | Where does the shop send, and for how much? | Spain 4.95, Portugal 6.95, and France, Germany and Italy 9.95. There is no free shipping, and a discount code does not lower it | 110, 117 |
| 7 | How is the VAT handled? | The prices already include it, at 21% for every country. The order shows how much of the total is VAT, and the total does not change | 110, 117, 120 |
| 8 | What does the checkout ask for? | Name, address and country. There is no payment, and the page says that it is a demo and that no real data is needed | 118, 121 |
| 9 | What if the total changes before the order is placed (a price, or a code that expires)? | The order is refused and the page shows the new total. Nobody pays an amount that they did not see | 110, 118, 121 |
| 10 | Can an order be cancelled? | No, and it has no states. So the stock only goes down, and `docker compose down -v` puts it back | 118 |
| 11 | How does the wishlist work? | Only with an account. It accepts sold out records, and adding a record to the cart does not take it off the list | 122, 123 |
| 12 | Which bugs are simulated? | Four: two stopped on the pull request and two that reach the nightly. The two that the plan has for the nightly would be caught earlier by the tests that these cards ask for, so Task 124 tries them and proposes others | 124 to 130 |
| 13 | May a known bug be merged into the public `main` again? | Yes, for 127 and 129, one at a time and with the owner's yes for each one | 127, 129 |

## Resolved Questions (2026-12-15)
- **Java version:** Java 25 LTS (D7).
- **Repository and license:** created by the owner, public, MIT (D8).
- **Empty search:** returns the whole catalogue (D9).
- **Frontend routing:** multi-page app (D10).
- **Pact files:** committed, with a drift check in CI (D11).
