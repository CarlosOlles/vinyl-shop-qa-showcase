# Task 103: README with the features and numbers of v2

**Priority:** HIGH

[tag:phase-4] [tag:docs] [tag:S]

**Description:** The README still shows v1: its features, numbers and screenshots are from 23 December 2026. Sorting, stock control and discount codes are finished (C9), so it should show them, the tests of today and the coverage that was measured. The story of a simulated bug stays in Task 96.

**Acceptance criteria:**
- [x] The README describes sorting, the stock limit and discount codes, and says that v2 is finished in `main` but not released yet.
- [x] The screenshots of the shop, the test pyramid, the pipelines and the Allure report are of v2. Each `alt` text says what its image shows, and the date of the screenshots is right.
- [x] The README says what each layer tests and gives the measured line coverage, branch coverage and mutation score next to their minimums, with the date and the run they come from.
- [x] The number of acceptance scenarios is right in `README.md` and in the introduction of `docs/traceability.md`, which still speaks only of v1.
- [x] `docs/traceability.md` names the tests of the limit of 50 characters of a discount code (Task 102).

**Verification:**
- [x] Every number was checked against the repository or a run, and the card says how.
- [x] Every link and image of the README works.
- [x] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** C9

**Parent:** None

**Children:** None

**Files likely touched:**
- `README.md`, `docs/images/`
- `docs/traceability.md`, `tasks/plan.md`
- The card of Task 96, which keeps only what is left

**Estimated scope:** S

**Notes:**
- The owner asked for it on 2026-12-25. It has to merge before Task 92, because nothing else merges while a known bug is in `main`.
- A source for the numbers: the nightly 51801381014 of `cfa59fa`, and the live report that it published.
- The two Slack screenshots cannot be taken again without the owner's Slack: keep them, with their date and commits, or replace them with text.

## Handoff (round 1)

**Summary.** The README shows v2: sorting, stock limit and discount codes in the text and in the screenshots, what each layer tests, and a new section with the measured coverage and mutation score next to their minimums. `docs/traceability.md` speaks of v1 and v2 and names the two tests of the limit of 50 characters. Card 96 keeps the story of a simulated bug, the bug log and the changelog.

**Files.** `README.md`; ten images in `docs/images/`, two of them new (`shop-sort.png`, `shop-stock.png`); `docs/traceability.md`; `tasks/plan.md` (one line); cards 96 and 103.

**How each number was checked**

| Number | Source |
|---|---|
| 638 tests, 936 cases, and the tests of each layer | The published pyramid page of nightly [51801381014](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51801381014), commit `cfa59fa` |
| Backend coverage: 364 of 370 lines, 104 of 114 branches | Totals of `jacocoTestReport.xml` in its artifact `reports-backend` |
| Frontend coverage: 755 of 771 lines, 367 of 379 branches | Artifact `reports-frontend`, and the table in the log of the job |
| Mutation score: 109 of 115, 6 without coverage, test strength 100% | Artifact `reports-mutation`, and the log of the job |
| Minimums | `CONSTRAINTS.md` |
| 74 scenarios, 45 of v1 and 29 of v2 | Sum of the summary table; `traceability-check.mjs` also counts 74 |
| 3 min 19 s and 3 min 53 s | `gh run list` for runs 51798712334 and 51801381014 |
| v1.0.0 is the latest release | `gh release list` |

After `cfa59fa`, `main` only got the sign-off of C9 (`9e5b9ed`), so the numbers are those of the code of today.

**Screenshots.** The shop: Playwright's Chromium against a Compose stack built from this worktree (own project, ports and image name, removed afterwards with its volume). The report: the published pages. The pipelines: two green runs on `main`, in a browser without a session. Every image was looked at. The pipeline images now show only the graph of jobs, so the photo and the name of the account are no longer in them; the duration is in the text.

**Tests and results.** No code changed, so no suite was run. `traceability-check.mjs` passes. Every link, anchor and image of the README was opened or found by a script, with none broken. The unit tests of the pipeline scripts pass.

**Skills used**
- documentation-and-adrs: its prose review was applied. The facts were listed and checked first, and the old text was compared so that no limit was lost (v2 not released, one nightly started by hand).
- playwright-best-practices: the screenshot scripts use role locators and wait for conditions, never for a fixed time.
- fixing-accessibility: each `alt` was compared with its image, and the new tables have headers.

**Decisions**
- The two Slack messages stay, labelled as v1 with their date.
- The pull request pipeline is shown with its run on `main`, which has the same jobs. The README says so.

**Pull request.** [#150](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/150). `pr-gate` is green in run 51804617028. The README was seen on GitHub in this branch: every image loads and the tables are readable.

**Remaining.** The status at the top of the README has to change when v2.0.0 is released (Task 97); card 96 says it too. The changelog is left for Task 96.


## Review report (round 1): APPROVED

Reviewed at `488c6f0`, with `main` at `9e5b9ed`. No blocking findings.

**Numbers, each checked again at its source**
- Tests: the live pyramid page of `cfa59fa` gives 638 tests and 936 cases, and the same tests per layer as the README and the `alt` text.
- Coverage and mutation, from the artifacts of nightly 51801381014: JaCoCo 364 of 370 lines and 104 of 114 branches; Vitest 755 of 771 lines and 367 of 379 branches; PIT 109 of 115, 6 without coverage, test strength 100%. The README names that run, its date and its commit. The minimums are those of `CONSTRAINTS.md`.
- Durations: 3 min 53 s (nightly, started by hand) and 3 min 19 s (push to `main`), from the times of the runs.
- Scenarios: counted in the eight GitHub issues, 45 of v1 and 29 of v2, 74 in total.
- The latest release is v1.0.0.

**Images.** The ten new ones were opened. Each one matches its `alt` text, shows v2 and has no personal data. The two Slack images did not change and are labelled as v1.

**Text.** The claims about the layers were compared with the tests: requests at the same time in `CartServiceIntegrationTest`; reload, Back and narrow screens in `e2e/tests`. The two tests of the 50 characters exist in `CartControllerTest`. Card 96 keeps only what is left.

**Checks run**
- `node .github/scripts/traceability-check.mjs`: passes, 311 references in 74 scenarios.
- `node --test .github/scripts/*.test.mjs`: 108 of 108.
- A script over the README: 47 different links, anchors and images, none broken.
- No code changed, so the other suites were not run locally; `pr-gate` ran them.

**Scope and secrets.** Only owned paths changed, and there are no secrets in the diff.

**Skill record of the worker.** Present, with evidence, and right for a change of documentation.

**Skills used in the review.** documentation-and-adrs, fixing-accessibility, playwright-best-practices; code-review-and-quality was preloaded.
