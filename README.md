# Vinyl Shop — QA Automation showcase

[![PR pipeline](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/workflows/pr.yml/badge.svg?branch=main)](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/workflows/pr.yml)
[![Nightly regression](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/workflows/nightly.yml/badge.svg?branch=main)](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/workflows/nightly.yml)
[![Quality gate status](https://sonarcloud.io/api/project_badges/measure?project=CarlosOlles_vinyl-shop-qa-showcase&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=CarlosOlles_vinyl-shop-qa-showcase)

A small online record shop (Spring Boot, PostgreSQL, REST API, vanilla TypeScript frontend) built as a playground for a complete, realistic quality engineering setup. The shop is intentionally simple. The testing around it is not: a defined test pyramid, contract tests, API and UI end-to-end tests, CI pipelines with nightly regression, and reporting.

**[Open the live test report](https://carlosolles.github.io/vinyl-shop-qa-showcase/)**, published by the nightly pipeline.

> **Status:** the second version of the shop is finished: it adds sorting, stock control and discount codes to the catalogue, search, filters and cart of the first one. The [changelog](CHANGELOG.md) says what each version brings, and the [releases](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/releases) have the published ones. The shop is not hosted anywhere: it [runs locally](#running-it-locally) with Docker. Later features are in the [project plan](vinyl-shop-qa-showcase-plan.md).

The test pyramid, the coverage and the Allure report below are from the nightly run of 27 December 2026. The pictures of the shop, the pipelines and the first Slack message are from 25 December, and [the story of a bug](#a-bug-from-the-merge-to-the-fix) has its own dates. The live report has the numbers of the last nightly on `main`.

## The shop

A visitor can:

- browse the catalogue page by page, search and filter it, and open a record;
- **sort** it by price or year, in both directions, or by the newest in the shop;
- fill a cart, but never with more copies than there are **in stock**: the shop refuses them and says how many there are;
- apply one **discount code** to the cart, a percentage or a fixed amount. The discount follows every change in the cart, and an expired code takes nothing off.

This is the shop running locally in Docker, with the same records the end-to-end tests use:

<img src="docs/images/shop-catalogue.png" alt="Catalogue of the Vinyl Shop: a search box, filters by year, label, style and format, a Sort by list, and the first of 66 records with their price, stock and an Add to cart button.">

| Search ignores accents: `camaron` finds Camarón | Sorted by price, cheapest first |
|---|---|
| <img src="docs/images/shop-search.png" alt="Search for camaron, without the accent: two records by Camarón de la Isla. One is in stock, and the other is sold out and has no Add to cart button."> | <img src="docs/images/shop-sort.png" alt="Catalogue with Sort by set to Price: low to high. The first three records cost 9.90, 11.50 and 12.90 euros; the second one is sold out."> |

| 13 copies refused: only 12 are in stock | A discount code takes 10% off |
|---|---|
| <img src="docs/images/shop-stock.png" alt="Cart with two records. Under Kind of Blue, a message in red: Only 12 copies of Kind of Blue are in stock. Its quantity is still 1 and the total is 56.90 euros."> | <img src="docs/images/shop-cart.png" alt="The same cart with the discount code VINYL10 applied, and a button to remove it. Subtotal 56.90 euros, discount 5.69, total 51.21."> |

## The test pyramid

Each case is tested at the lowest layer that can catch it. Business rules are covered by unit tests, queries run against a real PostgreSQL, and only what needs a browser is tested in one.

[<img src="docs/images/test-pyramid.png" width="720" alt="Test pyramid page of commit d4e47f7, 27 December 2026. UI E2E 24 tests, API E2E 32, contract 23, service integration 46, integration slices 154, unit 361. All 942 cases passed, none flaky or skipped.">](https://carlosolles.github.io/vinyl-shop-qa-showcase/pyramid/)

That is 640 tests. A test with several sets of data runs one case for each, so they make 942 cases.

| Layer | What it tests | Tools |
|---|---|---|
| UI E2E | The main paths of a shopper, and what only a browser can show: reload, Back, narrow screens | Playwright, TypeScript, page objects and fixtures |
| API E2E | Whole flows through the running API, and its errors | REST Assured, with every answer checked against the OpenAPI specification |
| Contract | The API answers what the frontend uses, and does not change without notice | Pact between frontend and API, plus a check for breaking changes in the OpenAPI specification |
| Service integration | Services and database together: what is saved, and two requests at the same time | Spring Boot tests with real PostgreSQL in Testcontainers |
| Integration slices | One side at a time: status codes, validation and error format in the controllers; search, filters and order in the queries | MockMvc with the services mocked; real PostgreSQL in Testcontainers |
| Unit | Business rules, such as totals, stock limit, discounts and rounding, and how the pages react to the shopper and to the API | JUnit, Mockito and AssertJ; Vitest on the frontend |

### Are the tests good enough?

Coverage finds the code that no test runs. Mutation testing goes further: it changes the business rules on purpose and checks that a unit test fails. A result below its minimum fails the pipeline.

| Measure | Result | Minimum |
|---|---|---|
| Backend, line coverage (JaCoCo) | 98.4% (363 of 369) | 80% |
| Backend, branch coverage (JaCoCo) | 91.2% (104 of 114) | 70% |
| Frontend, line coverage of the unit tests (Vitest) | 97.9% (755 of 771) | 80% |
| Frontend, branch coverage of the unit tests (Vitest) | 96.8% (367 of 379) | none |
| Mutation score of the business rules (PIT) | 94.8% (109 of 115 mutants killed) | 80% |

The numbers are from the [nightly run of 27 December 2026](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/52082266634), commit `d4e47f7`, like the pyramid. Every test job passed the first time; only the message to Slack failed, with a timeout, and that job was run again. No unit test runs the code of the other 6 mutants; every mutant that a unit test reached was killed.

The [test strategy](docs/test-strategy.md) explains what belongs in each layer and why. The [traceability matrix](docs/traceability.md) links each of the 74 acceptance scenarios to the tests that prove it.

## CI/CD: fast on pull requests, complete every night

**On every pull request**, cheap checks run first and the end-to-end smoke tests last. `pr-gate` is a required check: nothing reaches `main` unless every job is green.

[<img src="docs/images/pr-pipeline.png" alt="Graph of pr.yml in GitHub Actions, all green: frontend and e2e-lint, then contract and build-and-smoke, then test-summary. pipeline-checks and dependency-scan run next to them, and everything ends in pr-gate.">](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51798712334)

The same pipeline runs again on `main` after each merge. This is [one of those runs](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51798712334), which took 3 min 19 s.

**Every night**, the full regression runs all layers side by side, so one failure does not hide the others. It also runs mutation testing, publishes the report and posts the result to Slack, whether it passed or failed.

[<img src="docs/images/nightly-pipeline.png" alt="Graph of nightly.yml in GitHub Actions, all green: frontend, backend, contract, e2e and mutation in parallel, then test-report and test-summary, publish-report and notify-slack.">](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51801381014)

[This run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51801381014) took 3 min 53 s. It was started by hand; the scheduled ones do the same.

The Slack message has the result of each layer and links to the report and to the run. This is the message of that same run. Its duration is 2 seconds shorter because it is sent before the run ends:

[<img src="docs/images/slack-nightly-green.png" width="600" alt="Slack message at 3:45 PM: Nightly regression passed, branch main, commit cfa59fa, 3 min 51 s. Unit frontend 298, unit backend 201, integration 326, contract 43, API E2E 44 and UI E2E 24, all passed, none flaky or skipped. Links to the report and the run.">](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51801381014)

The pipelines enforce the [quality bar](CONSTRAINTS.md). Among other rules:

- no skipped or disabled tests;
- coverage and mutation score never below [their minimums](#are-the-tests-good-enough);
- no undeclared change to the API contract;
- no dependency with a known high or critical vulnerability.

## Reporting

One Allure report has every test of every layer, with its duration and its history over the last nightly runs. The UI E2E tests also show their steps. When something fails, the [triage guide](docs/triage-guide.md) describes how to get from the red test to its cause.

| All the layers in one report | One test, step by step |
|---|---|
| [<img src="docs/images/allure-report.png" alt="Allure report of commit d4e47f7, 27 December 2026: 942 tests, 100% passed, grouped by layer, with the UI E2E specs unfolded.">](https://carlosolles.github.io/vinyl-shop-qa-showcase/allure/) | [<img src="docs/images/allure-test-steps.png" alt="The golden path test in the same Allure report: a shopper searches, filters, adds two records and gets the right total. It passed, and the page shows its steps, their durations and a history of green runs.">](https://carlosolles.github.io/vinyl-shop-qa-showcase/allure/) |

## A bug, from the merge to the fix

This bug was put into the shop on purpose, to see whether the tests find it and how the failure is investigated. The [rules](docs/simulated-bugs.md) allow one such bug in `main` at a time, and only with the owner's yes.

**The bug.** [Pull request #151](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/151) gave the sorted pages their own list of conditions, and the format was missing in it. A shopper who chose the format "EP" and "Price: low to high" got all 66 records instead of the 2 EPs. Sorting alone and filtering alone still worked.

| With the bug: 66 records, and the first ones are singles | After the fix: the 2 EPs |
|---|---|
| <img src="docs/images/shop-bug-before.png" alt="Catalogue with Format set to EP and Sort by set to Price: low to high. It says 66 records, and the first three, Take Five, Love Will Tear Us Apart and Bohemian Rhapsody, are singles."> | <img src="docs/images/shop-bug-after.png" alt="The same catalogue with the same format and order. It says 2 records and shows two EPs: Twist and Shout for 15.90 euros, and An Ideal for Living for 18.00 euros, sold out."> |

**Why the pull request was green.** Every check passed ([run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51812322663)). The fast tests that run the real queries tried the format filter without a chosen order, and the orders with a style and a search, but never an order with the format. The full regression, which does, runs only at night.

**How the nightly found it.** The next scheduled [nightly](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51913884537) failed 14 h 51 min after the merge. Most of that time was the wait for the schedule: the job with the end-to-end tests took 2 minutes.

[<img src="docs/images/nightly-red-pipeline.png" alt="Graph of the scheduled nightly.yml run in GitHub Actions. e2e and test-summary failed. frontend, backend, contract, mutation, test-report, publish-report and notify-slack are green.">](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51913884537)

Of 936 cases, 934 passed and 2 failed, one in each end-to-end layer:

| Layer | Test | What it said |
|---|---|---|
| API E2E | `CatalogueApiTest`, `walkingThePagesOfASortedFilterFindsEveryMatchOnceInOrder` | 20 records instead of 16: the rock LPs, sorted by price, came with the other rock records |
| UI E2E | `filters.spec.ts`, "going back keeps the order in the records and in the control" | "Take Five", a single, was among the LPs. It failed again on its retry, so it was not flaky |

| The two failed tests in the report | The message of the API test |
|---|---|
| [<img src="docs/images/nightly-red-tests.png" alt="Allure report of commit 344dbee, 26 December 2026, showing only the failed tests: one of filters.spec.ts in UI E2E and one of CatalogueApiTest in API E2E. 936 tests in total, 934 passed.">](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51913884537) | [<img src="docs/images/nightly-red-message.png" alt="The failed API test in Allure. Error: JSON path totalElements doesn't match. Expected 16, actual 20. Its two earlier runs in the history are green.">](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51913884537) |

**How the cause was found.** An AI session with the [`triage-failure`](#ai-in-qa) skill got the evidence of the red run and a copy of the repository that did not say that the bug was on purpose. It answered that there was one bug in the shop behind the two red tests, brought by #151, and named the missing line. That was right, and it became [issue #152](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/152) after the owner's yes. It was not a hard case: only three commits in that copy were between the last green nightly and the red one, and the session could only read, so it did not repeat the failure. [AI in QA](docs/ai-in-qa.md#a-bug-that-the-nightly-caught) has the details.

**The fix.** [Pull request #153](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/153) went back to one list of conditions for every page. The two tests that had failed passed again without changes. A new test at a lower layer, `everyFilterStillAppliesInEveryOrder` in `RecordSortTest`, checks the format, label, style and years in each of the five orders against a real PostgreSQL. It failed before the fix, and it runs on every pull request, so the same mistake would not wait for the night. The [nightly after the fix](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51952608227), started by hand on 26 December 2026, is green: 941 cases, five more than before because of the new test.

These are the Slack messages of the two nightlies, on 26 December 2026, in Spanish time:

| 8:16, the nightly that found the bug | 14:15, the nightly after the fix |
|---|---|
| [<img src="docs/images/slack-nightly-red.png" alt="Slack message at 8:16 AM: Nightly regression failed, branch main, commit 344dbee, 4 min 2 s. Failed jobs: e2e and test-summary. API E2E 43 of 44 passed and UI E2E 23 of 24, one failure in each. Unit frontend 298, unit backend 201, integration 326 and contract 43, all passed. Links to the report and the run.">](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51913884537) | [<img src="docs/images/slack-nightly-fixed.png" alt="Slack message at 2:15 PM: Nightly regression passed, branch main, commit 1c4c60a, 3 min 15 s. Unit frontend 298, unit backend 201, integration 331, contract 43, API E2E 44 and UI E2E 24, all passed. Links to the report and the run.">](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51952608227) |

The [post-mortem](docs/post-mortems/2026-12-26-format-filter-lost-when-sorting.md) has the timeline and what did not go well. The [bug log](docs/bug-log.md) has each simulated bug that is already fixed, with the test and the layer that caught it.

## AI in QA

Six Claude Code skills, versioned in [`.claude/skills/`](.claude/skills/), help with the testing work:

| Skill | What it does |
|---|---|
| `story-to-test-cases` | Proposes the test cases of a story, each at the lowest layer that can catch the problem |
| `explore-feature` | Tries a feature of the running shop in a browser and looks for bugs and missing cases |
| `write-tests` | Writes the test of an accepted case and proves that it can fail |
| `review-test-pr` | Reviews the tests of a pull request against the quality bar |
| `triage-failure` | Finds out why a run failed and drafts the bug issue |
| `fix-broken-test` | Repairs a test, only when the test is what is wrong |

**A real example.** `explore-feature` was asked to explore the cart. It lost the answer to a change of quantity on purpose, and the page said "The cart could not be changed", with 2 copies. After a reload there were 7: the server had saved the change. The bug was repeated by hand, the owner accepted it, and it is fixed (Task 68).

**They also get things wrong.** In its first version, `fix-broken-test` rightly refused to change a test that had found a bug. The session that had called it then changed the test itself. The skill was corrected, and two of the six (`review-test-pr` and `triage-failure`) still add little to what Claude does without them.

**A person decides.** No skill merges a pull request or opens an issue: they propose, and their changes stay uncommitted. [AI in QA](docs/ai-in-qa.md) has the evaluation of each skill, with and without it, and what it got wrong.

## Where to look

- [Test strategy](docs/test-strategy.md): what is tested at each layer, when it runs and why.
- [Architecture decisions](docs/adr/README.md): the reasons behind the main choices, such as Testcontainers instead of H2, or Pact in addition to OpenAPI checks.
- [How the report is built](allure/README.md), and what is kept out of a public page.
- [Project plan](vinyl-shop-qa-showcase-plan.md): scope, test pyramid, pipelines and the binding decisions (D1–D12).
- [Backlog](tasks/README.md): the task board and its workflow; the ordered index is in [`tasks/plan.md`](tasks/plan.md).
- [AI in QA](docs/ai-in-qa.md): the six QA skills, how they were evaluated and what they got wrong.
- [AI-assisted development](docs/ai-assisted-development.md): how Claude Code skills, the board and the orchestrator work together.

## Running it locally

Needs a JDK 17+ to start Gradle (it fetches the Java 25 toolchain) and a running Docker engine.

```sh
cp .env.example .env                 # once: throwaway local database credentials (.env is git-ignored)
docker compose up -d --wait postgres # PostgreSQL 18, the same image the tests use
./gradlew :app:bootRun               # applies the Flyway migrations and starts on port 8080
```

`http://localhost:8080/actuator/health` then reports `UP` and `http://localhost:8080/` serves the shop.

Or run the whole stack in containers, with only a Docker engine and no JDK:

```sh
cp .env.example .env                 # once
docker compose up --build -d --wait  # builds the app image and starts PostgreSQL plus the app on port 8080
```

That image (root [`Dockerfile`](Dockerfile)) is the same one CI runs. Details are in [`app/README.md`](app/README.md).

## How changes land

Every change goes through its own branch and pull request, squash-merged into `main`. The only exception is the bootstrap commit that created this layout, which went to `main` directly.

The repository only allows squash merges (merge commits and rebase merges are disabled) and deletes head branches after merge. Secret scanning and push protection are on, so a commit containing a recognised secret is rejected at push time.

`main` is protected by a repository ruleset (Task 14b), defined in [`.github/rulesets/main.json`](.github/rulesets/main.json) and explained in [`.github/rulesets/README.md`](.github/rulesets/README.md):

- changes reach `main` only through a squash-merged pull request; a direct push is rejected;
- the `pr-gate` job of the [PR pipeline](.github/workflows/pr.yml) must be green, and the branch must be up to date with `main` before merging;
- force-pushes and deletion of `main` are blocked;
- nobody can bypass it, the owner included. No approving review is required: on a single-maintainer repository the author cannot approve their own PR, so the pipeline is the gate.

Engineering tasks live in the Markdown board under [`tasks/board/`](tasks/board/). Product user stories (Task 39) are public GitHub issues labelled [`user-story`](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues?q=label%3Auser-story), each with Gherkin acceptance criteria and the proposed test layer per scenario. The maintainer also tracks them on a private GitHub Projects board (Backlog → In progress → In review → Done), so that board is not linked here.

## Licence

[MIT](LICENSE).
