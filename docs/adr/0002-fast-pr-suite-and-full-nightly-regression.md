# ADR 0002: Fast suite on pull requests, full regression at night

- **Status:** Accepted
- **Date:** 2026-12-15
- **Related:** [test strategy](../test-strategy.md#pr-fast-suite-and-nightly-full-regression), plan sections 5 and 6, Tasks 10, 34, 35

## Context

Every change reaches `main` through a pull request, and the PR check is required for merging. That check has to be fast and reliable, or developers wait, re-run and start ignoring it.

The full test suite is not fast: complete API E2E and UI E2E suites against the running application, plus mutation testing, take far longer than the lower layers. Running all of it on every pull request makes the feedback loop slow without catching much more, because each rule is already tested at the lowest layer that can catch it.

Some risks, however, only appear when pieces that each pass their own tests are combined: two features interacting, a flow across services, frontend state across pages. Those risks need the full regression to run somewhere, on a regular schedule.

## Decision

Split the tests into two suites:

- **Fast suite** (`pr.yml`, on every pull request, required for merging): build, unit, integration with Testcontainers, contract tests (Pact consumer, provider verification, pact drift check, `openapi-diff`), API smoke and UI `@smoke`.
- **Full regression** (`nightly.yml`, on a daily schedule and on manual dispatch): every layer in full, including all API E2E, all UI `@regression` tests, mutation testing and coverage, with a unified report and a Slack notification.

Tests are assigned to a suite with tags (`@smoke`, `@regression`) and separate Gradle tasks, not by duplicating them.

## Alternatives considered

- **Everything on every pull request.** Maximum shift-left, but slow, more exposed to flakiness, and it blocks merges on slow, expensive suites. Rejected.
- **Only the fast suite, no scheduled regression.** Fast, but the cross-feature risks would never be exercised. Rejected.
- **Full regression on merge to `main` instead of nightly.** Gives per-commit attribution, but runs the expensive suites for every merge. The nightly batch matches common team practice and is enough for a project of this size. Rejected.

## Consequences

- A defect that breaks a single rule is caught on the pull request and never reaches `main`.
- A defect that lives between separately tested pieces can be merged and is caught by the next nightly run, which starts the triage flow (`docs/triage-guide.md`) and an entry in `docs/bug-log.md`. This outcome is intended: the bug log shows what each suite is worth.
- A nightly failure can only be attributed to a range of commits, not a single one; the triage guide covers how to narrow it down.
- GitHub disables scheduled workflows after 60 days without activity in a public repository, so a quiet period requires re-enabling the nightly.
