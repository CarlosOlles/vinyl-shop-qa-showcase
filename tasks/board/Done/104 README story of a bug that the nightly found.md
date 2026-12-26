## Review report, round 1 (2026-12-26): APPROVED

Reviewed commit `5d796d6`, pull request [#154](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/154). No blocking findings.

**Checked by the reviewer**
- **On purpose:** the first sentence of the section says it. The post-mortem and the bug log say it too.
- **Images:** the five were opened. Each shows what its `alt` text says, with the same numbers and names. They have no personal data (only the public name of the repository, in the package and the address of the report), and the files have no text metadata.
- **Times, from GitHub:** #151 merged on 25 December at 16:23:38 UTC; the scheduled run started at 07:12:33 and `e2e` ran from 07:12:40 to 07:14:40 on 26 December. That is 14 h 51 min and 2 minutes. #153 merged at 13:11:35.
- **Numbers, from the logs of `test-summary`:** red run 936 cases, 934 passed, one failure in API E2E and one in UI E2E. Green run 941 of 941, on `1c4c60a`, started by hand; only the integration layer grew, from 326 to 331.
- **Failures, from the log of `e2e`:** "Take Five" is in the first try and in the retry. 16 expected and 20 found is in the image of the report.
- **Run 51812322663:** on `0444192`, the last commit of #151, with every job green.
- **Why the fast tests missed it, in the code of `344dbee`:** `RecordFilterTest` sorts only by id; `RecordSortTest` combines an order with a style and a search, never with the format.
- **The triage:** the README agrees with `docs/ai-in-qa.md` and card 93, limits included.
- **Links:** every link and anchor of the README, the bug log, the post-mortem and `docs/ai-in-qa.md` works (138 links).
- **Scope:** only owned paths changed. Documentation only, so no suite of the shop was run. `traceability-check.mjs` passes, the unit tests of the pipeline scripts pass (131 of 131), and `pr-gate` is green on `5d796d6`.

**Not repeated:** the stacks behind the two images of the shop. The 66 and the 2 records are in the images, in issue #152 and in the review of 93.

**Findings:** none.

**Skill record of the worker:** complete, with evidence for each skill.

**Skills invoked:** `documentation-and-adrs`, `fixing-accessibility`; `code-review-and-quality` was preloaded.

# Task 104: README story of a bug that the nightly found

**Priority:** HIGH

[tag:phase-4] [tag:docs] [tag:simulated-bug] [tag:S]

**Description:** The scheduled nightly of 26 December 2026 failed because of the simulated bug of Task 92. The README should tell that story from start to end: what broke, why the pull request was green, how the nightly found it, how the cause was found and how it was fixed. The owner asked for it, with screenshots and links.

**Acceptance criteria:**
- [x] The README has a short section with the whole story, and says from its first sentence that the bug was put there on purpose.
- [x] It shows the failure: the red nightly with its jobs, the failed test in the report with its message, and what a shopper saw next to what they see after the fix. Each image has an `alt` text that says what it shows.
- [x] It links to the pull request that brought the bug, the red run, the bug issue, the fix, the green run after it and the bug log.
- [x] It says how long it took from the merge to the red run, which tests failed at which layer, why the fast checks missed it, what the blind triage answered and which faster test covers it now.
- [x] The card of Task 96 keeps only what is left.

**Verification:**
- [x] Every number, time and claim was checked against a run or the repository, and the card says how.
- [x] Every link and image of the README works, and no image has personal data.
- [x] `pr-gate` is green.

**Dependencies:** 93

**Parent:** None

**Children:** None

**Files likely touched:**
- `README.md`, `docs/images/`
- `tasks/plan.md`, the card of Task 96

**Estimated scope:** S

**Notes:**
- The owner asked for it on 2026-12-26. It merges after the fix of Task 93 and before Task 94.
- The live report shows the red run only until the next nightly replaces it, so its screenshots are taken first. Reports are deleted after 30 days: link to the run, and keep what the story needs as an image or text.

## Handoff

**Summary.** The README has the section "A bug, from the merge to the fix": the bug, why the pull request was green, the red nightly, the triage with its limits, the fix, the new test and the green nightly. It was written in two steps, because the live report shows the red run only until the next nightly.

**Files.** `README.md`; five new images in `docs/images/`; `tasks/plan.md` (line of 104, and 104 in the gate of C10; 93 already had its tick); cards 93, 96 and 104. After the review of 93: "State" and the actions of the post-mortem, the link to #153 in `docs/bug-log.md`, and the repeated "at checkpoint C7" in `docs/ai-in-qa.md`.

**Images** (Playwright's Chromium in new contexts without a session; each one was looked at and has no personal data)

| Image | From |
|---|---|
| `nightly-red-pipeline.png` | The page of run 51913884537, only the graph |
| `nightly-red-tests.png`, `nightly-red-message.png` | The live Allure report of `344dbee`, times in UTC, before the green nightly replaced it |
| `shop-bug-before.png` | A stack built from `344dbee` |
| `shop-bug-after.png` | A stack built from this branch, whose code is the one of `main` at `1c4c60a` |

The images of the report link to the run, not to the live report, which now shows another run. Both stacks had their own project, ports and image name, and were removed with their volumes; `vinyl-shop-app:local` is unchanged.

**How each number and claim was checked**

| Claim | Source |
|---|---|
| 66 records instead of 2; sorting alone and the format alone work | API of the stack with the bug: `format=EP` 2, `format=EP&sort=PRICE_ASC` 66, `sort=PRICE_ASC` 66. The page shows 66 too. After the fix both EP requests give 2 |
| 20 instead of 16, and why | Message in the report; `style=Rock&format=LP` gives 16, and with `sort=PRICE_DESC` 20 before the fix and 16 after it |
| 14 h 51 min | #151 merged on 25 December at 16:23:38 UTC; job `e2e` failed on 26 December at 07:14:40 UTC. The bug log and the post-mortem say the same |
| The job took 2 minutes | `e2e`, from 07:12:40 to 07:14:40 |
| 936 cases, 934 passed, 2 failed | `test-summary`, the pyramid page and Allure of the red run agree |
| "Take Five" among the LPs, and failed again on the retry | Log of the job `e2e` |
| Every check of #151 passed | Its checks, run 51812322663 on `0444192` |
| Why the fast tests missed it | In `344dbee`, `RecordFilterTest` filters by format in the default order only, and `RecordSortTest` sorts with a style and a search only. `RecordControllerTest` sends an order with a format, but its service is a mock, so the README says "the fast tests that run the real queries" |
| The triage and its limits | `docs/ai-in-qa.md` and card 93 |
| The new test failed before the fix; the two old ones pass without changes | Card 93, where the reviewer repeated it |
| 941 cases, five more | Pyramid page of run 51952608227: integration slices went from 271 to 276, the other layers are the same |

The totals of the pyramid section (638 tests, 936 cases) stay: they are of the run of 25 December, and the README says so.

**Tests.** No code changed, so no suite was run. `traceability-check.mjs` passes. A script opened every link, anchor and image of the README, with none broken.

**Skills used**
- documentation-and-adrs: the facts were listed with their source before writing, and its prose review was applied.
- playwright-best-practices: the scripts use role, label and text locators and wait for conditions, never for a fixed time.
- fixing-accessibility: each `alt` was compared with its image, and the tables have headers.

**Pull request.** [#154](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/154). The box of `pr-gate` is for the reviewer, because a commit that ticks it starts a new run.

**Remaining.** Nothing in this task. Task 96 keeps the check of the bug log and the changelog.
