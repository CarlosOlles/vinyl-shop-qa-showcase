# Task 91: Simulated bug: renamed order value

**Priority:** MEDIUM

[tag:phase-4] [tag:simulated-bug] [tag:contract] [tag:S]

**Description:** A backend refactor renames one value of `sort`. The developer updates the backend tests, but forgets the OpenAPI baseline and the frontend, which still sends the old value. It takes the place of the bug of the price format, which a slice test would catch before the contract.

**Acceptance criteria:**
- [x] The pull request looks like normal work, and `pr-gate` goes red because of the provider verification of the pact. The card has the link to the red run and the first test that failed at the lowest layer, also if it is another one.
- [x] The bug is fixed in the same pull request, without changing the test that caught it. Only the green version is merged.
- [x] `docs/bug-log.md` has its row: what caught it, `PR`, and the time from the push to the red check.

**Verification:**
- [x] The final diff against `main` has the refactor without the bug, or only the row and this card.
- [x] No test was removed, skipped or weakened.
- [x] `pr-gate` is green.

**Dependencies:** 88, C9

**Parent:** None

**Children:** None

**Files likely touched:**
- The type of the order in `domain`
- `docs/bug-log.md`

**Estimated scope:** S

**Notes:**
- The bug never reaches `main`.
- If the pull request stays green, stop: that is a missing test, and it is a finding.

## Trial before the pull request (2026-12-25, on `9e5b9ed`)

Every step of `pr.yml` ran in a temporary worktree, now removed. The trial was never pushed.

**The change:** `PRICE_ASC` becomes `LOWEST_PRICE` in `RecordSort`, `CatalogueService`, `RecordController`, their four test classes and `docs/api-conventions.md`. It has to be this value, because it is the only one in the pact. No assertion gets weaker.

| Trial | Tests that failed | Layer and job | `contract` job on GitHub |
|---|---|---|---|
| A. As the card says: `docs/openapi.yaml` is updated too | `filters.dom.test.ts` › `offers exactly the orders of the API contract` (expected `LOWEST_PRICE`, received `PRICE_ASC`), and the provider verification below | Unit, job `frontend`; contract | **Skipped**, because it needs `frontend` |
| B. The developer forgets `docs/openapi.yaml` | `FrontendContractVerificationTest` › `a request for the catalogue from the lowest price to the highest` (`expected status of 200 but was 400`) | Contract, job `contract` | Red |

Everything else passed in both, including the build, the API smoke and the UI smoke. In A, the provider verification ran only because the local script goes on after a failure. In B, the exact command of the `contract` job stops at the provider verification, so `openApiCheck` does not run.

**Why A does not work:** the unit test compares the orders of the page with `docs/openapi.yaml`, so updating the baseline makes the frontend tests fail first.

## Question for the owner (answered: B)

The bug of the card cannot make `pr-gate` red because of the provider verification. Rule 2 of `docs/simulated-bugs.md` says that the bug changes, not the test. Which one goes on?

1. **B: the developer also forgets the OpenAPI baseline (recommended).** The provider verification is the only test that fails, as the first criterion asks. The description of this card changes: "updates the backend tests, but not the OpenAPI baseline or the frontend".
2. **A: the bug stays as it is.** `pr-gate` is red because of the unit test of the frontend, and the bug log says so. The first criterion changes, and no pull request shows what the Pact contract catches.

In both, the bug is corrected in the same pull request and never reaches `main`.

**Answer (2026-12-25, in the chat with the orchestrator):** "yes option B". The description of this card says it since then; before, it said that the developer updates the baseline too.

## Red run

- Pull request: https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/149. The commit with the bug is `bc7de4d`.
- Run: https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51804449314
- Test that failed, the only one: `FrontendContractVerificationTest` › `theApiKeepsTheContract` › `vinyl-shop-frontend - a request for the catalogue from the lowest price to the highest`. Layer: contract, provider side.
- Message in the log of the job: `java.lang.AssertionError at FrontendContractVerificationTest.java:105`, `21 tests completed, 1 failed`. The log has no more detail. In the trial, with the same change, the report said `expected status of 200 but was 400` and `Expected header 'Content-Type' to have value 'application/json' but was 'application/problem+json'`.
- `frontend`, `e2e-lint`, `pipeline-checks`, `dependency-scan` and `build-and-smoke` were green. `test-summary` and `pr-gate` were red because of `contract`.
- **`openApiCheck` did not get to run**: the job runs `contractTest` first and stops at its failure. It would have failed too, because the baseline was not updated.

| UTC | |
|---|---|
| 15:06:44 | push with the bug |
| 15:08:34 | `contract` fails, after 1 min 50 s |
| 15:10:38 | `pr-gate` fails, 2 min 4 s later |

## Handoff (round 1)

**Implementation:** the first commit has the bug, and the second one corrects it by keeping `PRICE_ASC`. The names of the orders are the contract with the clients (ADR 0011). Against `main`, only the row of the bug log, the plan and this card change.

**Files:** `docs/bug-log.md`, `tasks/plan.md`, this card. The bug touched `RecordSort`, `CatalogueService`, `RecordController`, `RecordApiDocsTest`, `RecordControllerTest`, `RecordSortTest`, `CatalogueServiceTest` and `docs/api-conventions.md`, which are again as in `main`.

**Tests:**
- `./gradlew build contractTest` on the corrected commit (`eac6f58`): passed. The provider verification is 21 of 21, and the frontend unit tests are 298 of 298.
- `FrontendContractVerificationTest` and `frontend/pacts/` were never changed.
- `pr-gate` is green on `eac6f58`: https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51805495513

**Decisions:**
- The value is `PRICE_ASC` because it is the only one in the pact. **Finding, from reading the pact and the tests, not from a run:** if one of the other four is renamed and the baseline is forgotten, no Pact interaction fails. `openApiCheck` still does, because the baseline differs, and once the baseline is updated, `filters.dom.test.ts` fails. So there is no hole, but it would not be the pact that catches it.
- After #148 was merged, `main` was merged into this branch. Both rows of the bug log and every tick of the plan are kept. #147 adds its row at the same place, so it has a conflict to resolve.

**Documentation:** the row of the bug log. Nothing else, because the shop does not change.

**Skills used:**
- `test-driven-development`: the existing contract test was seen red with the bug and green after the correction, unchanged.
- `api-and-interface-design`: the correction keeps the published value instead of moving the client to a new one.
- `debugging-and-error-recovery`: the unexpected failure of `filters.dom.test.ts` in the first trial was traced to its cause, which led to option B.
- `git-workflow-and-versioning`: the bug, its correction and the records are separate commits, without rewriting the branch.
- `incremental-implementation`: trial, bug, red run, correction and records, one after the other.
- `documentation-and-adrs`: the row and this card. No ADR, because no decision changes.

**Remaining issues:** none.

## Review (round 1, 2026-12-25): APPROVED

Reviewed on `4ac1682`, which has `main` at `abb3920` merged in. No blocking findings.

**Rules of `docs/simulated-bugs.md`:**
- No test was removed, skipped or weakened. In `bc7de4d` the four backend test classes only change the name of the value: every assertion and every case is still there.
- The trial showed that a frontend unit test catches the original bug first, so the bug changed and not the test. The owner chose option B, and the card records it.
- The first description of the pull request (read in its edit history) says only that `:app:test` passes, and leaves "Contract" and "Docs updated" unchecked. It claims nothing false.
- The bug and its correction are separate commits, the branch was not rewritten, and the description now says that the bug was simulated.

**The correction:** the tree of `eac6f58` is identical to the parent of `bc7de4d`. Against `main`, only the bug log, the plan and this card differ.

**The red run** ([51804449314](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51804449314), commit `bc7de4d`), compared with the card and the bug log:
- The test, the message and "21 tests completed, 1 failed" are right. Only `contract` failed, plus `test-summary` and `pr-gate` because of it.
- The times are right: `contract` ended at 15:08:34 and `pr-gate` at 15:10:38. GitHub records the push at 15:06:43, one second before the card says, which does not matter.
- Reproduced in a temporary worktree of `bc7de4d`, now removed: the same single test fails, with `expected status of 200 but was 400` and the `Content-Type` that the card quotes from the trial.

**Tests run in this review:**
- `./gradlew build contractTest`: passed. The Java suites have 549 tests, 0 failed and 0 skipped, with 21 of 21 in the provider verification; `openApiCheck` passed. Gradle did not run the frontend unit tests or the Pact consumer tests again, because their inputs had not changed; the pipeline runs them.
- `node --test .github/scripts/*.test.mjs`: 108 of 108. `traceability-check.mjs`: right.

**Documentation:** the row follows the format of the log and says that `openApiCheck` did not run. The row of #148 and every tick of the plan are kept. Nothing else needs a change, because the shop is the same.

**Skill record of the worker:** present, with evidence, and it covers the change.

**FYI:** #147 adds its row at the same place, so it will have a conflict in `docs/bug-log.md`. Keep every row.

**Skills invoked:** `test-driven-development`, `api-and-interface-design`, `git-workflow-and-versioning`, `documentation-and-adrs`; preloaded: `code-review-and-quality`.
