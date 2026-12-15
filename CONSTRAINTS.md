# Constraints

The quality bar of the Vinyl Shop, written down as a contract. Every rule says what is checked, the threshold, why that number, and what enforces it. A rule with a number and no enforcement is an aspiration, so each row also says from which task the check is wired in.

Agreed with the owner on 2026-12-15 (Task 13). Last reviewed: 2026-12-15.

## How this file is used

- Read it before writing code or tests. Do not weaken it to make a change pass.
- **Only the owner changes this file** ([AI-assisted development, section 4](docs/ai-assisted-development.md#4-where-the-human-stays-in-the-loop)). Tightening a rule can be proposed in any PR; loosening one needs its own PR with the reason, never inside the change that was failing.
- A check that fails is fixed in the code or the test, not by moving the threshold, adding a suppression or adding an exception nobody discussed.
- **Every numbered check blocks; none only warns.** A failing PR check fails `pr-gate`; a failing nightly threshold fails the nightly run. A warning nobody reads would contradict the point of this project.
- Checks run where their cost allows ([ADR 0002](docs/adr/0002-fast-pr-suite-and-full-nightly-regression.md)): cheap ones locally and on every PR, expensive ones (mutation testing, full regression) in the nightly.

## Floor (always enforced, from today)

These need no numbers and no tooling beyond `git diff`. They are checked in every review (reviewer agent and the `review-test-pr` checklist) and, where noted, by a tool as well.

| # | Rule | Enforced by |
|---|------|-------------|
| F1 | **No skipped or disabled tests.** No `@Disabled`, `@Ignore`, `assumeTrue(false)`, `.skip`, `.only`, `test.fixme`, and no test deleted without the reason in the PR. A test that catches a real bug stays red until the fix lands. | Review (diff scan). PR pipeline from Task 34 reports skipped tests per layer; the count must be 0. |
| F2 | **No weakened assertions or thresholds.** No assertion removed from a test that stays, no expected value loosened to match a wrong result, no threshold in this file or in a build config lowered. | Review: compare against the branch point (`git diff main...HEAD`). |
| F3 | **No fixed waits.** No `waitForTimeout` in Playwright, no `Thread.sleep` or equivalent in any test. Wait for conditions (web-first assertions, network events, Awaitility-style polling). | Review. Proposed for Task 31: ESLint rule `playwright/no-wait-for-timeout` (eslint-plugin-playwright) in the Playwright project. |
| F4 | **No new suppressions that switch off a check.** No `@ts-ignore` / `@ts-nocheck`, no `eslint-disable`, no `@SuppressWarnings` without a comment saying why, and none of the coverage or mutation escape hatches: `istanbul ignore` / `v8 ignore`, new JaCoCo or PIT exclusions, `@Generated` used to hide code from coverage. | ESLint (`@typescript-eslint/ban-ts-comment` in `strictTypeChecked`) for the TypeScript comments; review for the rest. |
| F5 | **No unfinished work.** No stub that throws "not implemented", no empty `catch`, no `TODO` where the implementation should be. | Review. |
| F6 | **No secrets in Git**, ever. Real values live in `.env` (ignored) and GitHub Secrets. | GitHub secret scanning with push protection (enabled, Task 14a): an external check that rejects the push. Review. |
| F7 | **Tests document themselves.** Every test class or file has a header (Javadoc / TSDoc): pyramid layer, risk covered, why this layer, what is real and what is mocked. Non-obvious tests name their edge case. | Review (`review-test-pr` checklist). |
| F8 | **Configuration is commented.** Every GitHub Actions job, the PIT and JaCoCo setup, Testcontainers, the Playwright config, Allure and Slack say what they do and why. | Review. |
| F9 | **Lowest layer first.** A case is tested at the lowest layer that can catch it; UI E2E only for what needs a browser ([test strategy](docs/test-strategy.md#principles)). | Review; the traceability matrix (Task 38) shows it per acceptance criterion. |

## Enforced with numbers

| Dimension | Rule | Why this number | Checked by | Runs at | Wired in |
|-----------|-----------------|-----------------|------------|---------|----------|
| Frontend types | 0 type errors | Strict mode plus extra flags is the only safety net in a framework-free frontend | `npm run typecheck` (`tsc --noEmit`) | Locally; every PR | Now (local); Task 10 (PR) |
| Frontend lint and format | 0 ESLint errors or warnings, Prettier clean | A warning nobody fixes is noise; zero keeps the signal | Errors and formatting: `npm run lint` (ESLint exits non-zero on errors only). Warnings: review until Task 10 adds `--max-warnings 0` to `npm run lint` | Locally; every PR | Errors and formatting: now (local), Task 10 (PR). Warnings: planned, Task 10 |
| Test suites | 100% of tests pass, 0 skipped, at every layer | A red test is a finding, not a tolerance | Pass: `./gradlew build`, `npm test`, `npm run test:pact`, API smoke, Playwright `@smoke`. Skipped: none of these fails on a skip, so review (F1) until the PR pipeline reports the skipped count per layer and fails above 0 | Every PR (fast suite); nightly (full) | Pass: Task 10, extended in Tasks 34 and 35. Skipped: planned, Task 34 |
| Contract drift | Regenerated pact files identical to the committed ones (D11) | A stale contract would let a breaking change pass | `git diff --exit-code frontend/pacts` after the contract run | Every PR | Task 34 |
| API schema | 0 breaking and 0 undeclared changes against `docs/openapi.yaml` | The baseline is updated on purpose, never left stale | `./gradlew :app:openApiCheck` (`openapi-diff`) | Every PR | Task 23 |
| Backend line coverage | ≥ 80% of lines in `app` (JaCoCo) | High enough to force a test for every rule, low enough to allow configuration and boilerplate | `./gradlew :app:jacocoTestCoverageVerification` | Nightly | Task 33 |
| Backend branch coverage | ≥ 70% of branches in `app` (JaCoCo) | Branches are where boundary bugs live; slightly below lines because guard clauses and defensive branches are cheap to write and expensive to reach | `./gradlew :app:jacocoTestCoverageVerification` | Nightly | Task 33 |
| Mutation score | ≥ 80% of mutants killed in `domain` and `service` (PIT `mutationThreshold`) | Green-field code written with its tests; 80% is the usual "mature suite" bar, and the scope is small business rules where a surviving mutant is a real gap | `./gradlew :app:pitest` | Nightly | Task 33 |
| Frontend unit coverage | ≥ 80% of lines in `frontend/src` (Vitest `coverage.thresholds`, `@vitest/coverage-v8`) | Same bar as the backend: the frontend has real logic (cart, API client, rendering) and no framework to lean on | `npm --prefix frontend test -- --coverage` | Locally; every PR | Task 33 (provider and thresholds); Task 34 (PR) |
| Dependency vulnerabilities | 0 known vulnerabilities rated high or critical in the Gradle and npm dependencies | An outside opinion the agents cannot argue with; lower severities are handled through Dependabot alerts, not gated | A scanner chosen in Task 34 (`osv-scanner` or GitHub's dependency review action) over the Gradle dependencies and `frontend/package-lock.json` | Every PR | Task 34 |
| Flaky tests | 0 known flaky tests left open: every test that passes only on retry gets an issue labelled `flaky` and is fixed, never quarantined | Retries exist to detect flakiness, not to hide it | Playwright retries in CI only (Task 31); nightly report and Slack count flaky separately (Tasks 35, 37) | Nightly; PR | Tasks 31, 35, 37 |
| PR feedback time | Fast suite (`pr.yml`) finishes in ≤ 15 minutes wall clock | A required check slower than that gets re-run and resented ([ADR 0002](docs/adr/0002-fast-pr-suite-and-full-nightly-regression.md)) | GitHub Actions run duration | Every PR | Task 10; watched in Task 34 |

## Measured, not yet enforced

None. Every dimension the owner chose has a number and a check above.

## Out of scope for v1

- **Accessibility and performance budgets** (axe, Lighthouse, k6): the plan lists them as extras "only if time left" (plan, section 11, item 8). If they are added, they get a row above with a number and a command.

## Exceptions

None. An exception needs an ID, the rule, the path, the reason, an owner and an expiry date (at most 90 days), and is added by the owner.

| ID | Rule | Path | Reason | Owner | Expires |
|----|------|------|--------|-------|---------|
