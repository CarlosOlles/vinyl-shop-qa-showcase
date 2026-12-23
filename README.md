# Vinyl Shop — QA Automation showcase

> **Work in progress.** The repository is being built task by task; most of what is described below does not exist yet.

A small online record shop (Spring Boot, PostgreSQL, REST API, vanilla TypeScript frontend) built as a playground for a complete, realistic quality engineering setup. The shop is intentionally simple. The testing around it is not: a defined test pyramid, contract tests, API and UI end-to-end tests, CI pipelines with nightly regression, and reporting.

## Where to look

- [Project plan](vinyl-shop-qa-showcase-plan.md): scope, test pyramid, pipelines and the binding decisions (D1–D11).
- [Backlog](tasks/README.md): the task board and its workflow; the ordered index is in [`tasks/plan.md`](tasks/plan.md).
- [Test strategy](docs/test-strategy.md): what is tested at each layer, when it runs and why.
- Test reports: every test with its history (Allure), and the test pyramid with the tests per layer, generated every night. They are published at <https://carlosolles.github.io/vinyl-shop-qa-showcase/> once GitHub Pages is enabled. Until then, open the latest [nightly run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/workflows/nightly.yml) and download its `test-report` artifact (needs a GitHub login). How they are built: [`allure/README.md`](allure/README.md).
- [AI-assisted development](docs/ai-assisted-development.md): how Claude Code skills, the board and the orchestrator work together.

## Running it locally

Needs a JDK 17+ to start Gradle (it fetches the Java 25 toolchain) and a running Docker engine.

```sh
cp .env.example .env                 # once: throwaway local database credentials (.env is git-ignored)
docker compose up -d --wait postgres # PostgreSQL 18, same major version as production (Neon)
./gradlew :app:bootRun               # applies the Flyway migrations and starts on port 8080
```

`http://localhost:8080/actuator/health` then reports `UP` and `http://localhost:8080/` serves the shop.

Or run the whole stack in containers, with only a Docker engine and no JDK:

```sh
cp .env.example .env                 # once
docker compose up --build -d --wait  # builds the app image and starts PostgreSQL plus the app on port 8080
```

That image (root [`Dockerfile`](Dockerfile)) is the same one CI and the deployment run. Details are in [`app/README.md`](app/README.md).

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
