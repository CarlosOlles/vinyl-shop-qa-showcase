## Review report, round 1 (2026-12-26): APPROVED

Reviewed commit `63782cb`, pull request [#153](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/153). No blocking findings.

**Run by the reviewer, in a separate clone**
- **With the bug** (the shop's code of `344dbee`, the new test): `RecordSortTest` 5 failed of 15. They are the five orders of `everyFilterStillAppliesInEveryOrder`, each with "Other format" as the extra record.
- **With the fix:** `./gradlew :app:test` 524 of 524, 0 skipped.
- **Would the test see another forgotten filter?** Yes. Without the label, the style, the first year or the last year in `matching`, `RecordSortTest` fails each time.
- **The regression of the nightly, against the fixed jar:** `apiRegressionTest` 44 of 44 and `npm --prefix e2e test` 24 of 24. No file of `api-tests/` or `e2e/` changed.
- **By hand in the API:** "EP" gives 2 records with and without an order; Rock LPs 16 in both; Columbia, Jazz and LP 6 with an order. The whole catalogue has 66 records on 4 pages.
- `traceability-check.mjs` passes, and `pr-gate` is green on `63782cb`, which is up to date with `main`.
- **Not run:** `./gradlew build` as a whole (its parts are green in the pull request), PIT and the coverage gates.

**The code:** `app/src/main` is the same as before #151. One list of conditions, and nothing is left over from the second one.

**The post-mortem against the evidence:** every time and number that was checked is right.
- From GitHub: #151 opened 16:10:13, `pr-gate` green 16:14:14, merged 16:23:38; nightly started 07:12:33, `e2e` ended 07:14:40 (14 h 51 min 2 s after the merge).
- From the log of the run: API failure 07:13:56 (16 expected, 20 found), browser failure also in the retry 07:14:32, "Posted to Slack" 07:16:35. Issue #152 opened 12:55:02.
- From the files of the worker: triage ended 12:34:29, new test red 12:36, both regressions green 12:39.
- The line that says it was an exercise is needed by `docs/simulated-bugs.md`. The rest reads as an unintended bug, as the owner asked.

**Findings (none blocks)**
- **Optional:** `RecordSortTest`, the last assertion of the new test cannot fail alone. With 1 record on a page of 20, Spring Data takes the total from the list and does not run the count query. A page of size 1 would run it. The page and its count use the same conditions, and `orderCombinesWithTheSearchAFilterAndThePages` does run the count, so the risk is small.
- **Nit:** the row of `docs/bug-log.md` has no direct link to the fix (#153), which `docs/simulated-bugs.md` mentions. The post-mortem and the issue lead to it.
- **Nit:** `docs/ai-in-qa.md` says "At checkpoint C7" and "at checkpoint C7" in the same paragraph.

**Still open, on purpose:** the nightly on `main` after the merge. Its box stays without a tick. The orchestrator starts it with the owner's yes, and task 104 adds its link here. The same change should update "State" and the last two actions of the post-mortem, which say "Pending".

**Skill record of the worker:** complete, with evidence. The record of the blind session has the triage, and "bug on purpose" and "simulated bug" appear nowhere in it.

**Skills invoked:** `test-driven-development`, `review-test-pr`; `code-review-and-quality` was preloaded.

# Task 93: Triage and fix the lost format filter

**Priority:** MEDIUM

[tag:phase-4] [tag:triage] [tag:bug] [tag:S]

**Description:** The nightly is red because of the bug of Task 92. Follow `docs/triage-guide.md` from the failed run to the fix, as if nobody knew the cause.

**Acceptance criteria:**
- [x] `triage-failure` runs on the failed nightly in a context that does not know about the bug. The card compares its answer with the real cause.
- [x] After the owner's yes, a bug issue exists with the fields of the form and the label of its category.
- [x] The fix closes the issue, and the test that failed passes again without changes. If a lower layer could have caught the bug, it has a test now, seen failing before the fix.
- [x] `docs/bug-log.md` has its row, with the time from the merge to the failed run.

**Verification:**
- [x] A nightly on `main` after the fix is green, and the card has its link. ([Run 51952608227](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51952608227) on `1c4c60a`, started by hand with the owner's yes: 941 cases, none failed, flaky or skipped. Added by Task 104.)
- [x] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 92

**Parent:** None

**Children:** None

**Files likely touched:**
- The file that the triage finds
- A test at a lower layer, if one could have caught it
- `docs/bug-log.md`, `docs/ai-in-qa.md` (the result of the skill)

**Estimated scope:** S

**Notes:**
- Stops with `NEEDS-OWNER` before writing the issue.

## Answered: may the bug issue be opened? (2026-12-26)

**Asked in chat:** "Do you approve opening that bug issue on GitHub, starting one nightly by hand on main after the fix is merged, and marking the three triage suggestions as accepted?"

**The owner answered:** "yes, publish the fix. also write a small post-mortem as if the bug wasn't intended, in the bugfix branch"

Issue [#152](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/152) was opened with the draft below, and the [post-mortem](../../../docs/post-mortems/2026-12-26-format-filter-lost-when-sorting.md) is in this branch. The orchestrator starts the nightly after the merge. The question, as it was asked:

**Context:** the triage is done and the fix is ready on `fix/93-sorted-format-filter`, in a local commit. Nothing is pushed: there is no issue, no pull request and no new nightly.

**Question:** may the issue below be opened, with the labels `bug` and `triage: product`?

- **Yes (recommended):** the issue is opened as written, and then the pull request that closes it. After the merge, a nightly on `main` has to be green. **May that nightly be started by hand**, with `gh workflow run nightly.yml`? The time to detection is already measured, so it changes nothing. The other option is to wait for the scheduled one.
- **Yes, with changes:** say what to change. The draft says that the bug is simulated, as the title of #151 already does.
- **No:** the fix can go in without an issue, but this card and the rules ask for one. The bug stays in `main` meanwhile, and nothing else may be merged.

After the yes, with the text of the draft in `issue.md`:

```
gh issue create --title "[Bug]: The format filter is ignored when the catalogue has an order" --label bug --label "triage: product" --body-file issue.md
```

Then the number of the issue goes in the row of `docs/bug-log.md` and in the pull request ("Closes #...").

### Draft of the issue

Based on the draft of the skill, with the real commit. The API numbers of "EP" come from the card of Task 92.

````markdown
### Triage category

product (the application behaves wrongly)

### Where it was detected

Nightly regression

### Version / commit

344dbee59ecc0d63f28ba8633d5b8ae3e08d8eef (main)

### Steps to reproduce

1. At that commit: `cp .env.example .env`, then `docker compose up --build -d --wait`.
2. Open `http://localhost:8080/?label=Columbia&style=Jazz&format=LP`. It shows 6 records, all LPs.
3. In "Sort by", choose "Price: low to high" and press "Apply".
4. It shows 7 records. The first one is "Take Five", a single.

With the API: `GET /api/records?style=Rock&format=LP` has 16 records, and with `&sort=PRICE_DESC` it has 20.

With the tests, while the shop is running: `./gradlew :api-tests:apiRegressionTest --tests '*CatalogueApiTest'`, or `npx playwright test filters.spec.ts` in `e2e/`.

### Expected result

Only the records that match every filter, in the chosen order, with the same totals as without the order: #131, scenario "Order combined with search, filters and pages".

### Actual result

With any order, the format filter has no effect. Records of every format are shown and counted. "EP" with "Price: low to high" shows all 66 records on 4 pages, instead of 2 records.

### Test data

The seed catalogue, unchanged. Rock has 20 records and 16 are LPs. Columbia and Jazz has 7, and 6 are LPs.

### Logs

```shell
CatalogueApiTest > walkingThePagesOfASortedFilterFindsEveryMatchOnceInOrder() FAILED
JSON path totalElements doesn't match.
Expected: <16>
  Actual: <20>

filters.spec.ts:144 going back keeps the order in the records and in the control (failed again in the retry)
Error: expect(locator).toHaveText(expected) failed
+   "Take Five",
```

### Playwright trace / report

https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51913884537 (artifact `reports-e2e`, kept for 30 days)

### Suspected root cause

#151. The query of a page in a chosen order got its own list of conditions, `RecordSpecifications.matchingInOrder`, and `format(...)` is missing in it. Confirmed: with one shared list again, both tests pass without changes.

This bug was put in on purpose, to test the test suites (`docs/simulated-bugs.md`).

### Test and layer that caught it

- API E2E: `CatalogueApiTest`, `walkingThePagesOfASortedFilterFindsEveryMatchOnceInOrder`
- UI E2E: `filters.spec.ts`, "going back keeps the order in the records and in the control"
- Time to detection: 14 h 51 min from the merge until the job failed
````

## Blind triage

**Result: right.** One product bug behind the two red tests, high confidence, caused by #151, with the exact missing line. The comparison with the real cause is in [`docs/ai-in-qa.md`](../../../docs/ai-in-qa.md#a-bug-that-the-nightly-caught). It also proposed what the fix does (one shared list) and the lower test (an order with the format in `RecordSortTest`).

**How it was isolated**
- **Session:** a new `claude -p --strict-mcp-config` (2.1.358, Opus 5.6) that started with `/triage-failure`. The request had the number of the run and where the evidence was. It did not say that the bug was simulated or where it was.
- **Files:** a copy of the tree of `344dbee` without `tasks/`, the plan, `docs/simulated-bugs.md`, `docs/bug-log.md`, ADR 0010, `docs/ai-in-qa.md`, the `evals/` of the skills and `.mcp.json`. The lines about simulated bugs were taken out of `CLAUDE.md`, the triage guide, the list of ADRs and `docs/ai-assisted-development.md`.
- **History:** a new repository without a remote. It has the state of the last green nightly and the later commits that change the remaining files. The messages of #148 and #151 lost the sentences about the bug on purpose.
- **Evidence:** the logs, the raw results and reports, and the user stories, downloaded before. `results.json` of Playwright had the whole commit message, so that text was taken out. The HTML report of Playwright and the Allure site were left out. The commit ids were changed to those of the copy.
- **Check afterwards:** in the record of the session, it read only the copy and the evidence, and "bug on purpose" and "simulated bug" appear nowhere. It looked for `docs/bug-log.md`, which the guide mentions, and did not find it.

**Limits of this run**
- **It could only read.** The first version could run any command, left out the user's settings, and had a stand-in `gh` that answered that there was no access and wrote down each call. The permission check of Claude Code refused it, so it was not run. The second one had no stand-in `gh`, only the tools to read and `git log` and `git show`, with the normal settings. The skill could not repeat the failure.
- The rest of the disk was not blocked, only checked afterwards.
- The hidden files leave traces: `CLAUDE.md` links to a plan that is not there, and ADR 0002 says that some defects are expected to reach the nightly.

## Handoff

- **State:** ready for review. Issue [#152](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/152), pull request [#153](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/153). After the merge, a nightly on `main` has to be green, and its link goes in this card.
- **Fix:** `RecordRepository` and `RecordSpecifications` are again as before #151: one list of conditions for every page. A second list can lose a filter again, and #151 gave no measurement of a gain.
- **Lower test:** `RecordSortTest` `everyFilterStillAppliesInEveryOrder`, slice with PostgreSQL, so it runs on every pull request. Each extra record fails one filter (years, label, style or format). Before the fix it failed in the five orders, with "Other format" as the extra record.
- **Tests after the fix:**
  - `./gradlew build`: passed, with 524 of 524 in `:app:test` (519 before).
  - `apiRegressionTest`: 44 of 44. `npm --prefix e2e test`: 24 of 24. Both against the fixed shop, and no file of `api-tests/` or `e2e/` changed.
  - By hand in the API: "EP" gives 2 records with and without an order, and Rock LPs 16.
  - `traceability-check.mjs`: passed. Not run: PIT and the coverage gates, which are in the nightly.
- **Time to detection:** merged 2026-12-25 16:23:38 UTC. The nightly started at 07:12:33 the next day, and `e2e` failed at 07:14:40: 14 h 51 min.
- **Texts corrected:** the names of cards 92 and 93, `tasks/plan.md` and section 6 of the plan. `docs/simulated-bugs.md` has the owner's `BUG ON PURPOSE:` rule and what a blind copy needs.
- **Skills used:** `triage-failure` (in the nested session, on the red run), `test-driven-development` (the new test seen failing before the fix), `debugging-and-error-recovery` (cause confirmed and the original failure repeated as passing), `incremental-implementation` (test, fix, full regression, documents), `documentation-and-adrs` (documents checked against the run), `playwright-best-practices` (invoked; no browser test had to change).
- **Proposals:** `triage-failure-8` to `10` in `docs/ai-in-qa.md` are accepted.
- **Post-mortem:** its times come from GitHub, the log of the run and the local reports. The merge of the fix and the green nightly are pending in it.
