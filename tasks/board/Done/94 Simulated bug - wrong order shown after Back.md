## Review report, round 1 (2026-12-26): APPROVED for the merge, not as correct code

The bug is known and is now in `main`: [#155](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/155), squash commit `cc42b9b`, merged at 16:29 UTC. As with Task 92, this card stays in `In Review` until the pull request of the fix (Task 95), which brings it to `main`: the nightly has not found the bug yet.

**Checks against the rules**
- **It is the bug of this card, and only that one:** one file, 5 lines added and 6 removed. The sort control loses `autocomplete="off"`. Its name, options and default selection are the same; the three filters are not affected. The rest is a narrower type and a comment.
- **Rules met:** no test, assertion, threshold or check is touched; it is one mistake; there are no secrets; the bug of Task 92 was already fixed (nightly [51952608227](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51952608227) green on `1c4c60a`), and `main` had only documents and images since then.
- **Owner's yes:** to this pull request, by its number (below).
- **Text of the pull request:** nothing false found. It says that there is a bug on purpose, not which one, and that the regression runs in the nightly.
- **`pr-gate`:** green on `dd8b031`, which was up to date with `main` (`164c345`).

**Trial, repeated in part** on `dd8b031`, in a clean clone with its own Compose project (removed afterwards)

| Check | Result |
|---|---|
| Frontend lint; unit tests with coverage | pass; 298 of 298, 97.92% of lines |
| Playwright `@smoke` | 1 of 1 |
| `apiRegressionTest` | 44 of 44 |
| `npm --prefix e2e test`, once | 23 of 24 |
| The test that failed, 4 more times alone | failed 4 of 4 |

It is the expected test, with the message of the trial (`PRICE_ASC` expected, `YEAR_DESC` received). The address and the records were right before that assertion, so it fails for the intended reason. Not repeated: the other four full runs, the contract tests, the backend build, the dependency scan and the check by hand. The green run of #155 covers the contract tests, the build and the scan.

**Findings (none blocks)**
- **For Task 95:** the squash commit, the title of #155 and this card say that the bug is on purpose. The copy for the blind triage must hide them, and the artifacts of the run must be cleaned (Playwright writes the commit message in them).
- **For Task 95:** no fast test sees the missing attribute. Decide there if a unit test of it is worth having.
- **Skill record:** complete for this change.

**Skills invoked:** `frontend-ui-engineering`, `git-workflow-and-versioning`, `test-driven-development`; `code-review-and-quality` was preloaded. `review-test-pr` was not needed: no test changed.

## Answered: may #155 be merged with its known bug? (2026-12-26)

**The owner answered in chat: "yes, merge pull request 155".** The question, as it was asked:

[#155](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/155) has only the code. The merge needs a yes to this pull request ([rules](../../../docs/simulated-bugs.md#who-may-merge-it)); the yes to #151 does not count.

- **What stops working:** the shopper sorts by "Price: low to high", then by "Year: new to old", and goes back. The address and the records have the price order again, but "Sort by" still says "Year: new to old". If they then change a filter and press Apply, the records change to the year order, which they did not ask for. It happens when the browser loads the page again on Back. When it restores the page from memory, the control is put right by other code. The records, the filters, the prices and the cart are not affected.
- **Trial:** everything that `pr.yml` runs passes. The full regression failed 5 of 5 times, each time only because of the expected test (below).
- **Plan to take it out:** after the merge, nothing else is merged until the fix, updates of dependencies included, and no version is released. The scheduled nightly on `main` finds it and is not started by hand. Task 95 triages it, asks for a yes to the issue, and fixes the shop without changing the test that failed. The next nightly has to be green. If the nightly stays green, fails for another reason, or the fix has to wait, #155 is reverted first.
- **Options:** yes, and the exercise starts with the next scheduled nightly; or no, and #155 is closed and 94 and 95 are left out or get another bug.
- **Recommendation:** yes, if nothing else has to be merged for a day or two.

## Trial (2026-12-26, on `164c345`, in a temporary worktree that was not pushed and is removed)

The change: `sortSelect` builds its own select and no longer uses `filterSelect`, "because the order is not a filter". `filterSelect` is what sets `autocomplete="off"`, so the sort control loses it. The part of the comment about the order goes too.

| Check of `pr.yml` | With the bug |
|---|---|
| `pipeline-checks`: actionlint, 131 script tests, traceability | pass |
| `dependency-scan`: vulnerability gate | pass |
| `frontend`: lint, 298 of 298 tests, coverage (97.92% of lines, 80% needed) | pass |
| `e2e-lint`: lint and types | pass |
| `contract`: `contractTest :app:openApiCheck`, pacts unchanged | pass |
| `build-and-smoke`: `build` without contract and frontend tests | pass |
| API smoke with `OpenApiValidationTest`; Playwright `@smoke` (1 of 1) | pass |

`test-summary` and `pr-gate` only exist in GitHub.

| Full regression, each of 5 runs | Result |
|---|---|
| `apiRegressionTest` | 44 of 44 |
| `npm --prefix e2e test` | 23 of 24 |

The test that failed in the five runs, and no other: `e2e/tests/filters.spec.ts`, "going back keeps the order in the records and in the control", UI E2E, in the nightly job `e2e`. Message: `expect(locator).toHaveValue(expected) failed. Expected: "PRICE_ASC" Received: "YEAR_DESC"`. Without the bug it passed in the nightly [51952608227](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51952608227), on `1c4c60a`; `main` has only documents since then.

**Not run:** the nightly jobs `backend` and `mutation`. The change is only in the frontend.

**What the shopper sees** was checked in Chromium against the packaged shop, with label "Columbia": after Back the address had `sort=PRICE_ASC` and the control "Year: new to old". Adding "Year from" 1960 and applying opened `sort=YEAR_DESC`.

**Why no fast test sees it (for Task 95):** the unit tests use an emulated DOM, which does not put form values back on Back. They cover only the page restored from memory. A unit test could check the attribute, but not what the browser does with it.

## Handoff, round 1 (2026-12-26)

- **Files in #155:** `frontend/src/components/filters.ts` only, the same diff as in the trial. No test, threshold or check is touched.
- **This card** stays uncommitted in the worktree `94-filter-form`, for the pull request of the fix (Task 95). Do not remove that worktree.
- **Title and commit** start with `BUG ON PURPOSE:`. The body of both says that there is a bug and where the rules are, not which one it is. The description says that the regression runs in the nightly; it does not say that the behaviour is unchanged. A blind triage must hide both.
- **`pr-gate`:** green on `dd8b031` ([run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51955581878)), every job passed.
- **Skills used:** `test-driven-development`: no test was written, on purpose; the existing test was seen failing five times because of the change. `incremental-implementation`: one change, cheap checks before slow ones. `playwright-best-practices`: repeated runs without retries, to tell a real failure from a flaky one. `git-workflow-and-versioning`: one atomic commit, staged diff checked.
- **Skills not used:** `frontend-ui-engineering` and `fixing-accessibility`: nothing is designed or improved here.
- **Documentation:** none in #155, by the rules. For the fix: the row of the bug log, this card, `tasks/plan.md` and section 6 of the plan.

# Task 94: Simulated bug: wrong order shown after Back

**Priority:** MEDIUM

[tag:phase-4] [tag:simulated-bug] [tag:frontend] [tag:human] [tag:S]

**Description:** A tidy-up of the filter form drops what keeps the sort control right after the Back button. The control shows one order and the results have another. It takes the place of the bug of the year without a lower bound, which a unit test catches today.

**Acceptance criteria:**
- [x] In a throwaway worktree, the full regression fails because of the UI regression test of the control after going back, five times out of five, and everything that `pr.yml` runs passes.
- [x] The owner has said yes to merging this known bug into `main`.
- [x] The change looks like normal work, removes or weakens no test, and is merged with `pr-gate` green. The title of the pull request and the subject of the squash commit start with `BUG ON PURPOSE: refactor(94): ` (rule of the owner since 2026-12-25). They need not name the bug; this card does.

**Verification:**
- [x] The card has the runs of both suites with the bug, before the merge.
- [x] The next nightly on `main` is red because of it, and the card has its link. ([Run 52072793399](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/52072793399), scheduled, on `cc42b9b`: only the expected test failed, also in its retry. Added by Task 95.)

**Dependencies:** 93

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/components/filters.ts`

**Estimated scope:** S

**Notes:**
- Stops with `NEEDS-OWNER` before the merge. Task 95 takes it out again; merge nothing else in between.
- If a fast test catches it, do not weaken that test. Say so and propose another bug.
- Use the scheduled nightly, so that the time to detection is real.
