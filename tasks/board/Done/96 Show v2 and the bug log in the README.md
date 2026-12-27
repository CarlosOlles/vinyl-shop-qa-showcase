## Review report, round 1 (2026-12-27): APPROVED

Reviewed on `2671a71`, base `d4e47f7` (up to date). No findings that block. Each claim was checked against its source, not against the handoff.

- **Shop and API changes in the changelog:** they match `git diff v1.0.0..HEAD -- docs/openapi.yaml`, `Cart`, `DiscountCode` and the seed of `V5__create_discount_code.sql`: `sort`, the 409 above the stock, the two operations of the code, the four new fields and the new meaning of `total`.
- **74 scenarios, 29 new:** the v2 rows of `docs/traceability.md` add up to 29, and v1.0.0 had 45. The check of the matrix passes.
- **Where each bug was caught:** seen in the logs of the five red runs. `CartTest` and `CartServiceIntegrationTest` (2 of 519), `RecordSearchTest` (7 of 519), the Pact verification (1 of 21), and `e2e` in the nightlies of #151 and #155.
- **Three bugs never reached `main`:** the squash commits of #147 and #149 have only documents, and the one of #148 has the corrected search. #151 and #155 were merged with their bug, and #153 fixed the first before #155 was merged.
- **Plan, section 6:** right for Tasks 90, 91 and 94. Commit `bc7de4d` changed the backend and its tests, and neither `docs/openapi.yaml` nor the frontend.
- **Not released:** the changelog says so, there is no tag or release v2.0.0, and the README keeps its status for Task 97.
- **Card 95:** right. In attempt 1 of run 52082266634 only `notify-slack` failed (TimeoutError); attempt 2 is green and repeated only that job. The report has 942 cases, all passed.
- **`docs/ai-in-qa.md`:** the two proposals are accepted, as the owner said, and the count is right.
- **Links:** a separate script opened every link and anchor of the changed documents, the README and the bug log: 129 local and 42 on the web, none broken.
- **Scope and skill record:** only the files of the task changed, without secrets. The two skills of the worker have evidence.

**Tests run:** `traceability-check.mjs` passes; pipeline script tests 131 of 131. The suites of the shop were not run locally, because only documents changed; the pull request ran its fast suite and `pr-gate` is green on `2671a71`. The merge waits for it again on the commit with this report.

**Skills invoked:** `documentation-and-adrs`, `git-workflow-and-versioning`; `code-review-and-quality` was preloaded.

# Task 96: Show v2 and the bug log in the README

**Priority:** MEDIUM

[tag:phase-4] [tag:docs] [tag:S]

**Description:** The README is what a recruiter reads. Task 103 already shows the features, tests and numbers of v2, and Task 104 tells the story of a simulated bug. What is left is to check the bug log with all its rows, and the changelog.

**Acceptance criteria:**
- [x] `docs/bug-log.md` has a row for each simulated bug, and every link in it works.
- [x] `CHANGELOG.md` has the changes of v2, simulated bugs included.

**Verification:**
- [x] Every new number and claim was checked against the repository or a run, and the card says how.
- [x] `pr-gate` is green. ([Run 52101662326](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/52101662326) on `c543ae1`; the commit after it only changes this card.)

**Dependencies:** 93, 95, 103, 104

**Parent:** None

**Children:** None

**Files likely touched:**
- `README.md` (only if a link or a number is no longer right)
- `docs/bug-log.md` (corrections only)
- `CHANGELOG.md`

**Estimated scope:** S

**Notes:**
- The status at the top of the README says that v2 is finished but not released. Task 97 changes it when v2.0.0 is out.


## Handoff, round 1 (2026-12-27)

**Pull request:** [#158](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/158)

**What changed**
- **`CHANGELOG.md`:** the section 2.0.0, with the simulated bugs as simulated and where each one was caught. It has no date: the introduction says that a version missing from the releases page is not released yet, so the text stays right before and after Task 97.
- **`docs/ai-in-qa.md`:** `triage-failure-11` and `-12` are `accepted` (the owner in chat, 2026-12-27: "acepto las dos propuestas"), and so is the sentence that counts the proposals.
- **Card 95:** the nightly after the fix, with its red first attempt.
- **`tasks/plan.md`:** the boxes of 94, 95 and 96.
- **Plan, section 6:** the rows of the bugs of Tasks 90, 91 and 94 no longer say that they were not tried. The ones of 90 and 91 were added on 2026-12-27, after the first handoff, when the orchestrator gave this task the whole section.
- **No change:** `docs/bug-log.md` and `README.md`. The check found no mistake in the bug log and no broken link in either.

**How each number and claim was checked**

| Claim | Checked against |
|---|---|
| Five simulated bugs, five rows | Cards 89 to 92 and 94, and the rows of the bug log |
| Which tests caught them | The logs of the failed jobs in runs 51803282713 (2 of 519 failed), 51803405357 (7 of 519), 51804449314 (1 of 21) and 52072793399 (1 of 24). For #151, the two tests are from the review of Task 104; here only its `e2e` job was seen red |
| Times to detection | GitHub. #155 merged 26 December 16:29:27 UTC, `e2e` red 27 December 07:08:04: 14 h 38 min. #151 merged 25 December 16:23:38, `e2e` red 26 December 07:14:40: 14 h 51 min. For the three bugs caught on their pull request, the end of the failed job and of `pr-gate` |
| Three bugs never reached `main`, two did | The titles and merge commits of #147, #148, #149, #151 and #155, and the fixes #153 and #157. Issues #152 and #156 are closed |
| What v2 does, and its API | `git diff v1.0.0..HEAD` of `docs/openapi.yaml`, `DiscountCode`, `NotEnoughStockException`, the seed of `V5__create_discount_code.sql` and stories #131 to #133. The shop was not started |
| Section 6, bug of Task 90 | Its card, the bug log and the log of run 51803282713: `CartTest` and `CartServiceIntegrationTest` failed |
| Section 6, bug of Task 91 | Its card, the bug log and the files of `bc7de4d`. The row said that `docs/openapi.yaml` was updated, and it was not: the trial showed that a frontend unit test would fail first, and the owner chose the other version ("yes option B") |
| 74 scenarios, 29 new | `docs/traceability.md` and its check |
| Nightly after the fix | Run 52082266634, on `d4e47f7`. Attempt 1: every job green except `notify-slack`, whose log says "the request failed (TimeoutError)". Attempt 2: `notify-slack` says "Posted to Slack", and the other jobs keep the times of attempt 1. The artifact `test-report` has 942 cases: 0 failed, flaky or skipped |
| Links | A script opened every link and anchor of the five changed documents, the README and the bug log: 129 local and 41 on the web, none broken |

**Tests:** `node .github/scripts/traceability-check.mjs` passes. `node --test .github/scripts/*.test.mjs allure/*.test.mjs`: 131 of 131. The suites of the shop were not run locally, because only documents changed.

**Remaining, outside the files of this task**
- `notify-slack` makes a nightly red when Slack does not answer, although every test passed. Whether it should try again is a question for the owner.

**Decisions:** no ADR, because nothing about the design changes.

**Skills used**
- `documentation-and-adrs`: each claim checked against its source before and after writing.
- `git-workflow-and-versioning`: changelog written for readers and grouped by what changes for them; only owned files staged, no force push.
