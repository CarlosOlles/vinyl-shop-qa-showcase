# Vinyl Shop — QA Automation showcase

[![PR pipeline](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/workflows/pr.yml/badge.svg?branch=main)](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/workflows/pr.yml)
[![Nightly regression](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/workflows/nightly.yml/badge.svg?branch=main)](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/workflows/nightly.yml)

A small online record shop (Spring Boot, PostgreSQL, REST API, vanilla TypeScript frontend) built as a playground for a complete, realistic quality engineering setup. The shop is intentionally simple. The testing around it is not: a defined test pyramid, contract tests, API and UI end-to-end tests, CI pipelines with nightly regression, and reporting.

**[Open the live test report](https://carlosolles.github.io/vinyl-shop-qa-showcase/)**, published by the nightly pipeline.

> **Status:** the first version of the shop (catalogue, search, filters, cart) and everything on this page work today. The shop is not hosted anywhere: it [runs locally](#running-it-locally) with Docker. Later features are in the [project plan](vinyl-shop-qa-showcase-plan.md). Finished versions are published as [releases](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/releases), and the [changelog](CHANGELOG.md) says what is in each one.

The screenshots below are from 23 December 2026. The live report and the pipelines have the current numbers.

## The shop

A visitor can browse the catalogue page by page, search and filter it, open a record and fill a cart. This is the shop running locally in Docker, with the same records the end-to-end tests use:

<img src="docs/images/shop-catalogue.png" alt="Catalogue of the Vinyl Shop: a search box, filters by year, label, style and format, and the first of 66 records with their price, stock and an Add to cart button.">

| Search ignores accents: `camaron` finds Camarón | The cart adds up the total |
|---|---|
| <img src="docs/images/shop-search.png" alt="Search for camaron, without the accent: two records by Camarón de la Isla, one in stock and one sold out."> | <img src="docs/images/shop-cart.png" alt="Cart with three records, one copy of each, at 24.90, 32.00 and 29.00 euros. Each has a quantity box and a Remove button. Total: 85.90 euros."> |

## The test pyramid

Each case is tested at the lowest layer that can catch it. Business rules are covered by unit tests, queries run against a real PostgreSQL, and only what needs a browser is tested in one.

[<img src="docs/images/test-pyramid.png" width="720" alt="Test pyramid page. UI E2E 15 tests, API E2E 27, contract 16, service integration 36, integration slices 115, unit 224. All 626 cases passed, none flaky or skipped.">](https://carlosolles.github.io/vinyl-shop-qa-showcase/pyramid/)

| Layer | Tools |
|---|---|
| UI E2E | Playwright, TypeScript, page objects and fixtures |
| API E2E | REST Assured, with every answer checked against the OpenAPI specification |
| Contract | Pact between frontend and API, plus a check for breaking changes in the OpenAPI specification |
| Integration | Spring Boot tests: services and queries with real PostgreSQL in Testcontainers, controllers with MockMvc |
| Unit | JUnit, Mockito and AssertJ; Vitest on the frontend |
| Quality of the tests | Mutation testing (PIT) and coverage (JaCoCo, Vitest) |

The [test strategy](docs/test-strategy.md) explains what belongs in each layer and why. The [traceability matrix](docs/traceability.md) links each of the 45 acceptance scenarios to the tests that prove it.

## CI/CD: fast on pull requests, complete every night

**On every pull request**, cheap checks run first and the end-to-end smoke tests last. `pr-gate` is a required check: nothing reaches `main` unless every job is green.

[<img src="docs/images/pr-pipeline.png" alt="Pull request pipeline in GitHub Actions, 3 min 43 s: frontend and e2e-lint, then contract and build-and-smoke, then test-summary. pipeline-checks and dependency-scan run next to them, and everything ends in pr-gate.">](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/workflows/pr.yml)

**Every night**, the full regression runs all layers side by side, so one failure does not hide the others. It also runs mutation testing, publishes the report and posts the result to Slack, whether it passed or failed.

[<img src="docs/images/nightly-pipeline.png" alt="Nightly pipeline in GitHub Actions, 3 min 18 s: frontend, backend, contract, e2e and mutation in parallel, then test-report and test-summary, publish-report and notify-slack.">](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/workflows/nightly.yml)

The Slack message has the result of each layer and links to the report and to the run. These are from two runs on the same morning:

| Commit `b07c0e3` | Commit `3d8d0fc` |
|---|---|
| [<img src="docs/images/slack-nightly-1.png" alt="Slack message at 9:47: Nightly regression passed, branch main, commit b07c0e3, 3 min 16 s. Unit frontend 177, unit backend 139, integration 227, contract 29, API E2E 39 and UI E2E 15, all passed. Links to the report and the run.">](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51289711063) | [<img src="docs/images/slack-nightly-2.png" alt="Slack message at 10:13: Nightly regression passed, branch main, commit 3d8d0fc, 3 min 37 s. Unit frontend 177, unit backend 139, integration 227, contract 29, API E2E 39 and UI E2E 15, all passed. Links to the report and the run.">](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51294499773) |

The pipelines enforce the [quality bar](CONSTRAINTS.md). Among other rules:

- no skipped or disabled tests;
- at least 80% line coverage in backend and frontend, and 70% branch coverage in the backend;
- at least 80% of the mutants killed in the business rules;
- no undeclared change to the API contract;
- no dependency with a known high or critical vulnerability.

## Reporting

One Allure report has every test of every layer, with its duration and its history over the last nightly runs. The UI E2E tests also show their steps. When something fails, the [triage guide](docs/triage-guide.md) describes how to get from the red test to its cause.

| All the layers in one report | One test, step by step |
|---|---|
| [<img src="docs/images/allure-report.png" alt="Allure report: 626 tests, 100% passed, grouped by layer, with the UI E2E specs unfolded.">](https://carlosolles.github.io/vinyl-shop-qa-showcase/allure/) | [<img src="docs/images/allure-test-steps.png" alt="The golden path test in Allure: a shopper searches, filters, adds two records and gets the right total. It shows the steps, their durations and the history of three runs.">](https://carlosolles.github.io/vinyl-shop-qa-showcase/allure/) |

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
