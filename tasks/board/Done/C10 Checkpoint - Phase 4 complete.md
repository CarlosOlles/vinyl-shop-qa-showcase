## Review report, round 1 (2026-12-27): APPROVED

Reviewed at `b3c399c`. No blocking finding. The evidence was checked by samples; the full suites and the visits by hand to the five bugs were not repeated.

**Checked, and right:**

- **Comparison with C9** (`9e5b9ed` to `4c6e8b2`): every changed line of code and tests was read. The four lines deleted from test files are header comments. Two tests were added, with 6 cases. `api-tests/`, `e2e/`, `.github/`, `CONSTRAINTS.md`, the test strategy, the build files, the pact and the API specification have no difference. The only change of the shop's code is the refactor of the search, which still removes the accents of both sides.
- **Nightly** [52082266634](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/52082266634): on `d4e47f7`, 9 of 9 jobs green in attempt 2. In attempt 1 only `notify-slack` failed, with the TimeoutError that the card quotes. Its log counts 640 tests and 942 cases. Only documents changed between `d4e47f7` and `4c6e8b2`.
- **GitHub Pages:** the entry page names this commit and this run, `pyramid/` says "All 942 cases passed", and `allure/` answers.
- **Other runs:** 52103765682 (green, `main`), 52072793399 (scheduled, red in `e2e`) and 51803282713 (red, #147) are as described.
- **Bug log:** one row for each of the five simulated bugs.
- **`traceability-check.mjs`:** passed, 314 references in 74 scenarios.
- **Sign-off:** recorded with name, date and follow-up (Task 105). It limits itself to C10 and this merge; v2.0.0 still needs its own yes.
- **Scope:** only this card and its line in `tasks/plan.md`. The skill record fits a change without code.

**Findings:**

- **Nit:** the description of the pull request still says that it waits for the sign-off, and names the card in `In Progress`. The squash commit has its own text, so nothing of that reaches `main`.
- **FYI:** the README still says 638 tests and 936 cases, as the card reports. The owner has not answered that question yet; it goes with Task 97.

**Skills invoked:** `code-review-and-quality` (preloaded), `git-workflow-and-versioning`.

# Checkpoint C10: Phase 4 complete (after Tasks 88–96)

**Priority:** HIGH

[tag:phase-4] [tag:checkpoint] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms that v2 is finished, that no simulated bug is left in the shop, and that the bug log tells what really happened. The worker runs every check below and records the evidence in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself.

**Acceptance criteria:**
- [x] Every simulated bug has its row in the bug log, and trying each one by hand on `main` shows the right behaviour.
- [x] Compared with C9, no test was removed, skipped or weakened, and no threshold changed.
- [x] The last nightly on `main` is green, and its report is on GitHub Pages.
- [x] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [x] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C9, 78, 79, 88, 89, 90, 91, 92, 93, 94, 95, 96

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS

## Handoff (round 1, 2026-12-27): NEEDS-OWNER

The three checks pass on `main` at `4c6e8b2`. None of the five simulated bugs is left in the shop. Only the owner's sign-off is missing.

### 1. The five simulated bugs

Tried on a stack built from `4c6e8b2` (project `c10`), with the API and in Chromium 161. A script outside the test suites did the visits. The records it expected came from SQL queries, and the discounts from its own calculation. There were no page errors and no console errors.

| Bug | What was tried | Result now |
|---|---|---|
| Accents in the search (89) | "Camarón", "camaron", "CAMARÓN" and "CAMARON" | All four find the same 2 records |
| Discount applied twice (90) | `VINYL10`, then more copies, another record, and removing it | One discount after each change: 2 copies of 24.90 cost 44.82, before and after a reload. In the API, the answer to each change and the next read agree |
| Renamed order value (91) | "Price: low to high", and the other three orders by price and year | All 66 records, in order, on every page |
| Format filter lost with an order (92, 93) | "EP" with "Price: low to high" in the browser. In the API: EP, LP, a style and a label with each of the five orders, and a range of years with one | "EP" shows its 2 records. Every filter finds the same records as SQL |
| "Sort by" after going back (94, 95) | Price, then year, then Back with a real reload. Also Back from the page of a record | The records and the control both have the price order, and the next "Apply" keeps it |

The bug log has a row for each one. The runs on GitHub confirm the tests that failed in #148, #149, #151 and #155, and the times of the two nightlies. For #147, only the red run itself was checked ([51803282713](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51803282713), on the commit with the bug), not its log.

### 2. Tests and thresholds, compared with C9

Compared `9e5b9ed` (the merge of C9, with the same code as `cfa59fa`, where its evidence was collected) with `4c6e8b2`.

- **Removed, skipped or focused tests:** none. The only matches of the search are the project's own checks against skipped tests.
- **Deleted or changed assertions:** none, so there is nothing to explain. The four lines deleted in test files are comments of two headers, rewritten to name the new risks.
- **Added:** two tests. `RecordSortTest` `everyFilterStillAppliesInEveryOrder` (5 cases, for bug 92) and one in `filters.dom.test.ts` for `autocomplete` (1 case, for bug 94). So 936 cases became 942.
- **Not changed at all:** `api-tests/`, `e2e/`, `.github/`, `CONSTRAINTS.md`, `docs/test-strategy.md`, the Gradle and npm files, the pact and the API specification. So no threshold and no configuration changed, and the tests that caught the two nightly bugs are the same.
- **Code of the shop:** the only difference is the refactor of the search in `RecordSpecifications` (#148, without its bug).

Every suite also ran here on `4c6e8b2`, with no failure and none skipped:

| Command | Result |
|---|---|
| `./gradlew build --rerun-tasks` | Passed: 524 tests of the app, 21 contract, 8 of the specification comparison, 1 specification export, 299 frontend |
| `:api-tests:apiRegressionTest` | 44 of 44 |
| `npm --prefix e2e test` | 24 of 24 |
| `traceability-check.mjs` | Right: 314 references in 74 scenarios |

Mutation and coverage did not run here. The nightly below checked both, on the same code.

### 3. Nightly

The last nightly on `main` is [52082266634](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/52082266634), started by hand on `d4e47f7`, after the fix of 95.

- **Attempt 1 was red** only because of `notify-slack`: "The message was not posted to Slack: the request failed (TimeoutError)". The other 8 jobs were green.
- **Attempt 2 is green in its 9 jobs.** It repeated only `notify-slack`. The tests did not run again, and they had already passed: 942 cases, none failed, flaky or skipped.
- **Report:** [GitHub Pages](https://carlosolles.github.io/vinyl-shop-qa-showcase/) shows this run, commit `d4e47f7` and "All 942 cases passed". The Allure report opens too.
- **Merged since:** only #158 (`4c6e8b2`). It changes the changelog, `docs/ai-in-qa.md`, the plans and cards, and no code, test or workflow. The pipeline of `main` is green on it: [52103765682](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/52103765682).
- **No scheduled nightly has run since the fix.** The last scheduled one, [52072793399](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/52072793399), is the red one that found bug 94.

### 4. Found, none blocking

1. **Possible task (LOW):** `slack-message.mjs` tries once, with a limit of 10 seconds, so a slow answer from Slack turns a good nightly red. A retry would avoid that, but if Slack did get the first message, it would arrive twice.
2. **Possible task (LOW), or part of 97:** the README says 638 tests and 936 cases. That was right on `cfa59fa`, the commit of its picture. Now there are 640 and 942.

### Decisions and documentation

- No other document changes, because nothing in the shop or the tests changed. `tasks/plan.md` gets its tick with the sign-off.
- The stack `c10`, its volume and its image were removed. Nothing else in Docker was touched.

### Skills used

- `playwright-best-practices`: locators by role and assertions that wait, in the browser script.
- `code-review-and-quality`: the comparison with C9 starts with the tests, and every deleted line was read.
- `git-workflow-and-versioning`: one commit with only this card, checked before the push.
- Not used: `test-driven-development`, because no code or test changed.

**Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/159

**Files:** this card.

### Questions for the owner

1. **Sign-off.** Do you sign off C10, so that the release of v2.0.0 (Task 97) can start?
   - **A (recommended):** yes, with the evidence above.
   - **B:** wait for the next scheduled nightly first. It would run the same code again, so it adds little, and Task 97 waits a day.
2. **Slack.** Should `notify-slack` try again after a timeout? I recommend yes, with one retry, as a LOW task after the release: a message that arrives twice is better than a red nightly without a real failure.
3. **README numbers.** Should Task 97 update them? I recommend yes, together with the picture they describe.

## Sign-off

The owner, Carlos Ollés, signed off C10 on 2026-12-27, in chat ("sí!"), together with the merge of this pull request. The answers to the questions above:

1. **Sign-off:** yes. Task 97 can be prepared; publishing v2.0.0 needs its own yes.
2. **Slack:** yes, one retry after a timeout, and today instead of after the release. It is Task 105.
3. **README numbers:** not answered yet. The question goes to the owner again with Task 97.
