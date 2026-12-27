# Task 106: README with the current numbers and Slack messages

**Priority:** HIGH

[tag:phase-4] [tag:docs] [tag:slack] [tag:S]

**Description:** The README still shows the numbers of 25 December and two Slack messages of v1. The owner asked for the current numbers, and for the Slack messages of the nightly that found the simulated bug, before publishing v2.0.0 and a post about the project on 28 December 2026.

**Acceptance criteria:**
- [x] The number of tests and cases, the pyramid picture and the Allure picture are of the same run and commit, the newest complete nightly, and their `alt` texts and dates say so.
- [x] The Slack message of a v2 nightly (`slack-nightly-green.png`, commit `cfa59fa`, 25 December, 15:45 Spanish time) replaces the two of v1. The old images are removed if nothing else uses them.
- [x] The story of the bug shows the red message (`slack-nightly-red.png`, commit `344dbee`, 26 December, 8:16) next to the green one after the fix (`slack-nightly-fixed.png`, commit `1c4c60a`, 26 December, 14:15), each linked to its run.
- [x] Every image has an `alt` text that says what it shows, and none has personal data.
- [x] Numbers that belong to an old run, such as the 936 cases of the red nightly, stay as they were.

**Verification:**
- [x] Every number, time and link was checked against its run, and the card says how.
- [x] `pr-gate` is green.

**Dependencies:** C10

**Parent:** None

**Children:** None

**Files likely touched:**
- `README.md`, `docs/images/`

**Estimated scope:** S

## Handoff (round 1)

**Summary.** The test pyramid, the coverage table and both Allure pictures of the README are now of the nightly 52082266634 (commit `d4e47f7`, 27 December 2026). The Slack message of a v2 nightly replaces the two of v1, and the story of the bug shows the red message next to the green one after the fix.

**Files.** `README.md`; in `docs/images/`: `test-pyramid.png`, `allure-report.png` and `allure-test-steps.png` taken again, `slack-nightly-green.png`, `slack-nightly-red.png` and `slack-nightly-fixed.png` added as the owner's captures came, `slack-nightly-1.png` and `slack-nightly-2.png` removed (nothing else used them); `tasks/plan.md` (line of 106); this card.

**How each number was checked**

| Number | Source |
|---|---|
| 640 tests, 942 cases, and the tests of each layer | The published pyramid page, which names `d4e47f7`; the Allure report gives 942 too |
| Backend coverage: 363 of 369 lines, 104 of 114 branches | Totals of `jacocoTestReport.xml` in the artifact `reports-backend` of the run |
| Frontend coverage: 755 of 771 lines, 367 of 379 branches | Artifact `reports-frontend`, and the log of the job |
| Mutation score: 109 of 115, 6 without coverage | Artifact `reports-mutation`, and the log of the job |
| The message to Slack failed with a timeout, and only that job ran again | Jobs of attempts 1 and 2, and the log of attempt 1: `TimeoutError`. The other eight jobs passed in attempt 1 and kept their times in attempt 2 |
| Slack at 15:45, 8:16 and 14:15 | The job `notify-slack` of runs 51801381014, 51913884537 and 51952608227 ended at 14:45:42, 07:16:38 and 13:15:26 UTC, one hour less than in Spain |
| Commits, results and cases in the three messages | The commit and result of each run in the API. The layers add up to 936, 936 and 941, as the README says for those runs |
| 3 min 51 s in the message and 3 min 53 s in the text | Both are right: the message is sent before the run ends. The README says so |

**Images.** Playwright's Chromium in a new context without a session, on the live report, with the size and framing of the old pictures. Every image that changed was looked at and has no personal data: the Slack ones show only the app, its avatar and the result.

**Tests and results.** No code changed, so no suite was run. `traceability-check.mjs` passes, and the unit tests of the pipeline scripts pass. A script opened the 64 links, anchors and images of the README, with none broken; its 18 images have an `alt`, and no file in `docs/images/` is unused.

**Decisions**
- The coverage table was updated too, although the card does not name it, so that all the numbers of that section are of one run.
- `allure-test-steps.png` was taken again, because it shows the total of cases next to the other picture.
- The pictures of the shop and the pipelines stay, with their date of 25 December. The numbers of the story of the bug did not change.

**Skills used**
- documentation-and-adrs: each fact was checked at its source before writing, and the old text was compared so that no limit was lost.
- fixing-accessibility: each `alt` was compared with its image; the new table has headers.
- git-workflow-and-versioning: one documentation change, and the staged diff was checked before the commit.

**Remaining.** The status at the top of the README changes with the release (Task 97). The box of `pr-gate` is for the reviewer.

**Pull request.** [#161](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/161).

## Review (round 1): APPROVED

Reviewed at `2be3f63`, with the six new or changed images opened one by one. No blocking findings.

**Checked against the sources, independently of the handoff**
- Run 52082266634, commit `d4e47f7`: the published pyramid page gives 640 tests and 942 cases, with the same tests per layer as the README. The artifacts give 363 of 369 lines and 104 of 114 branches (JaCoCo), 755 of 771 and 367 of 379 (Vitest), and 109 mutants killed and 6 without coverage (PIT).
- The sentence about the job that ran again is true and short. In attempt 1 only `notify-slack` failed (`TimeoutError` in its log); the other eight jobs have the same times in both attempts.
- Slack messages: commit, result, duration and each number in the pictures agree with the `alt` texts. `notify-slack` ended at 14:45:42, 07:16:38 and 13:15:26 UTC, so 15:45, 8:16 and 14:15 in Spain. The layers add up to 936, 936 and 941.
- The run of 25 December lasted 3 min 53 s and its message says 3 min 51 s: the explanation in the README is right.
- The 936 cases of the red nightly did not change.
- No picture has personal data: the Slack ones show only the app, its avatar and the result.

**Tests.** `traceability-check.mjs`: right, 314 references. `node --test .github/scripts/*.test.mjs`: 108 of 108. Every external link of the README answers 200, every relative path exists, and `docs/images/` has 18 files, all used. No application code changed, so the suites are left to `pr-gate`.

**Accessibility.** The 18 images have an `alt` text, and the new table has headers that say what each message is.

**Skill record.** Present, with evidence, and right for a documentation change.

**Skills invoked:** fixing-accessibility, documentation-and-adrs (code-review-and-quality preloaded).

**`pr-gate`.** The pull request is merged only with it green on the last commit, after Task 105 and with `main` merged into the branch.
