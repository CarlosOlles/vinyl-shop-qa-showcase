# Task 104: README story of a bug that the nightly found

**Priority:** HIGH

[tag:phase-4] [tag:docs] [tag:simulated-bug] [tag:S]

**Description:** The scheduled nightly of 26 December 2026 failed because of the simulated bug of Task 92. The README should tell that story from start to end: what broke, why the pull request was green, how the nightly found it, how the cause was found and how it was fixed. The owner asked for it, with screenshots and links.

**Acceptance criteria:**
- [ ] The README has a short section with the whole story, and says from its first sentence that the bug was put there on purpose.
- [ ] It shows the failure: the red nightly with its jobs, the failed test in the report with its message, and what a shopper saw next to what they see after the fix. Each image has an `alt` text that says what it shows.
- [ ] It links to the pull request that brought the bug, the red run, the bug issue, the fix, the green run after it and the bug log.
- [ ] It says how long it took from the merge to the red run, which tests failed at which layer, why the fast checks missed it, what the blind triage answered and which faster test covers it now.
- [ ] The card of Task 96 keeps only what is left.

**Verification:**
- [ ] Every number, time and claim was checked against a run or the repository, and the card says how.
- [ ] Every link and image of the README works, and no image has personal data.
- [ ] `pr-gate` is green.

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

## Handoff (round 1, first of two steps): waits for Task 93

**Done.** The images that will disappear are taken, and the README has the section "A bug, from the merge to the fix" with everything known today. Committed on the branch only: not pushed and no pull request, so that nothing here tells the answer to whoever triages in Task 93.

**What Task 93 still has to give.** Each gap in the README has the text `PENDING-93`; `grep PENDING-93 README.md` has to find nothing before the pull request is opened.
- The bug issue, what the blind triage answered, and how it compares with the real cause.
- The pull request of the fix, and the faster test with its layer.
- The green nightly after the fix.
- `docs/images/shop-bug-after.png`: the shop built from the fixed `main`, format "EP" and "Price: low to high", 900 x 680 at scale 1.5, like the image before the fix. Its heading and `alt` text are to be written from what it shows (2 records are expected: `format=EP` without an order gives 2).
- The time in the bug log: the README says 14 h 51 min. Both have to agree.

**Images** (Playwright's Chromium in new contexts without a session; each one was looked at and has no personal data)

| Image | From |
|---|---|
| `nightly-red-pipeline.png` | The page of run 51913884537, only the graph |
| `nightly-red-tests.png`, `nightly-red-message.png` | The live Allure report of `344dbee`, times in UTC |
| `shop-bug-before.png` | A stack built from this worktree at `344dbee` (project `t104`, own ports and image; removed with its volume) |

The entry page and the pyramid of the red run were also taken, but the README does not use them: the Allure image and the table already say the same. They are not in Git. They are in the scratchpad of the session (`t104/entry.png`, `t104/pyr.png`), and the artifact `test-report` of the run keeps the pages until 25 January 2027.

**How each number and claim was checked**

| Claim | Source |
|---|---|
| 66 records instead of 2; sorting alone and the format alone work | API of the stack with the bug: `format=EP` 2, `format=EP&sort=PRICE_ASC` 66, `sort=PRICE_ASC` 66 of 66. The page shows 66 too |
| 20 instead of 16, and why | Message in the report; `style=Rock&format=LP` gives 16, and 20 with `sort=PRICE_DESC` |
| 14 h 51 min | #151 merged on 25 December at 16:23:38 UTC; job `e2e` failed on 26 December at 07:14:40 UTC |
| The job took 2 minutes | `e2e`, from 07:12:40 to 07:14:40 |
| 936 cases, 934 passed, 2 failed | Table of `test-summary`, the pyramid page and Allure agree |
| "Take Five" among the LPs, and failed again on the retry | Log of the job `e2e` |
| Every check of the pull request passed | Checks of #151, run 51812322663 on `0444192` |
| Why the fast tests missed it | `RecordFilterTest` filters by format in the default order only. `RecordSortTest` sorts with a style and a search only. `RecordControllerTest` does send an order with a format, but its service is a mock, so the README says "the fast tests that run the real queries" |

**Other changes.** Card 96 keeps the bug log and the changelog and depends on 104. `tasks/plan.md` has the line of 104.

**Tests.** No code changed, so no suite was run. The links, anchors and images of the README were checked with a script.

**Skills used**
- documentation-and-adrs: the facts were listed with their source before writing, and its prose review was applied.
- playwright-best-practices: the scripts use role, label and text locators and wait for conditions, never for a fixed time.
- fixing-accessibility: each `alt` was compared with its image, and the tables have headers.

**For the orchestrator**
- The title of #151 was changed to "BUG ON PURPOSE: ..." on 25 December at 16:25 UTC, after the merge. The triage of 93 must not see it.
- In `tasks/plan.md`, the gate of C10 waits for "88–96" and does not name 104. Only the line of 104 was in this task's scope.
