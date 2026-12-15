# Vinyl Shop — QA Automation showcase

> **Work in progress.** The repository is being built task by task; most of what is described below does not exist yet.

A small online record shop (Spring Boot, PostgreSQL, REST API, vanilla TypeScript frontend) built as a playground for a complete, realistic quality engineering setup. The shop is intentionally simple. The testing around it is not: a defined test pyramid, contract tests, API and UI end-to-end tests, CI pipelines with nightly regression, and reporting.

## Where to look

- [Project plan](vinyl-shop-qa-showcase-plan.md): scope, test pyramid, pipelines and the binding decisions (D1–D11).
- [Backlog](tasks/README.md): the task board and its workflow; the ordered index is in [`tasks/plan.md`](tasks/plan.md).
- [AI-assisted development](docs/ai-assisted-development.md): how Claude Code skills, the board and the orchestrator work together.

## How changes land

Every change goes through its own branch and pull request, squash-merged into `main`. The only exception is the bootstrap commit that created this layout, which went to `main` directly.

## Licence

[MIT](LICENSE).
