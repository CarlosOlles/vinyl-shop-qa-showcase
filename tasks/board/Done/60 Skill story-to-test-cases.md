## Review, round 2 (2026-12-24): APPROVED

Reviewed at `edbcfdb`. The three required corrections of round 1 are in the document and in the card, and match the code and the evaluation logs:

1. **Proposal 3** now says that no unit test checks the header count on the record page, and that two browser tests do, one of them on every pull request. The missed smoke test is also listed under "What it got wrong".
2. **Proposal 2** now names `docs/openapi.yaml` ("Current price of one copy").
3. **"What it does not add"** now lists the three small gaps that only the runs without the skill found.

The optional note on proposal 6 was added, and the new wording of proposal 4 is right: no backend test repeats a change of quantity.

**Nothing else changed** since round 1: `SKILL.md` and `evals/` are the same, `main` (#94) was merged, and only owned paths differ from it. No open findings.

**Tests:** `traceability-check.mjs` passes. `pr-gate` has to be green on the final commit before the merge.

**Skills invoked:** those of round 1; none was needed again for these text corrections.

---

## Review, round 1 (2026-12-24): CHANGES_REQUESTED

Reviewed at `68516db`. The skill is good and can stay as it is. Three statements in `docs/ai-in-qa.md` are wrong, and the owner decides at C7 from that text. No new evaluation run is needed.

### Required

1. **Proposal 3 (header count on the record page): "Only the nightly browser test checks it on that page" is false.** `e2e/tests/golden-path.spec.ts` line 51 checks `recordPage.header.cartLink` = `Cart (2)`, and it is `@smoke`, so it runs on every pull request. The skill's own row S-29 names only `cart.spec.ts`, although the run had opened `golden-path.spec.ts`. Correct the text (no unit test checks it, the browser tests do, one of them on every pull request) and say that the skill missed the smoke test.
2. **Proposal 2 (price that changes later): "Only a comment in `CartLine` says it does" is false.** The published API says it too: `docs/openapi.yaml` line 417, "Current price of one copy", from `CartDto` line 53, and also `frontend/src/api/cart.ts` line 15. "No test changes a price" is right. This matters for the decision: the behaviour is already documented to API users, and only the story leaves it open.
3. **"What it does not add" leaves out a third gap.** Without the skill, the run of #9 also found that no test of the record page checks that API text is not rendered as HTML (`without/record-detail-by-issue-number.md`, "The two gaps" and P3). The final version of the skill did not find it, as proposal 7 says. So Claude alone found three small gaps that the final skill missed, not two. Correct the document and the same sentence in the handoff below ("With and without the skill").

### Optional

- Proposal 6: `catalogue.test.ts` ("shows the API's detail for a Problem Details error") already uses a message with `<b>x</b>`, but checks only the string. The skill's row S-23 says so, and it helps the decision.

### Verified

- **Stock 0 gap (proposal 1): right.** In a throwaway worktree, `Cart.add` was changed to refuse a record with stock below 1. `:app:test` (358) and `:app:contractTest` (14) all stayed green. The API and browser cart tests add only records that are in stock.
- **Proposal 5: right.** No request in `RecordControllerTest` or `api-tests` sends `size=1` to `/api/records`.
- **Proposal 11, wrong layer: right.** `CatalogueServiceTest.catalogueIsOrderedByIdAscending` is a unit test, and row S-09 of the run says so.
- **Counts match** between the document, the card, the PR and the graders: 7 + 7 + 6 + 8 = 28 checks, 26 with the skill and 16 without. The cart run has 37 cases, 33 with a test, 4 to write and 5 questions, and the extract is faithful.
- **Order of work:** the logs of #8, #9 and #12 show the cases sent before the matrix, the tests or the code were opened. The sorting run looked first, as the document admits.
- **Limits:** the `disallowed-tools` block is identical to the one in the document. The fake `gh` log has only the two reads.
- **Story text** in the cart case is issue #12 without its layers. No file outside the owned paths, no secrets.
- **Skill record:** complete and with evidence.

**Tests:** `node .github/scripts/traceability-check.mjs` passes; `pr-gate` is green on `68516db`. The branch is one commit behind `main` (#94) and has to be updated before the merge.

**Skills invoked:** `code-review-and-quality` (preloaded), `documentation-and-adrs`, `security-and-hardening`, `anthropic-skills:skill-creator`.

---

# Task 60: Skill story-to-test-cases

**Priority:** MEDIUM

[tag:phase-3] [tag:ai] [tag:skill] [tag:S]

**Description:** From a user story with acceptance criteria, the skill proposes test cases (positive, negative and boundary) and the pyramid layer of each one, with the reason. It only proposes: it writes no tests.

**Acceptance criteria:**
- [x] Given a story (issue number or text), it returns a table with the case, its type, the acceptance criterion it covers, the lowest layer that can catch it and why, and whether an existing test already covers it.
- [x] It lists what the story leaves open as questions, instead of inventing a requirement.
- [x] The skill follows the conventions of Task 59. The skill's section in `docs/ai-in-qa.md` says what it does, when to use it and what it must not do, and shows the real run below: what it proposed, what was right, what was wrong. The owner's decision on each proposal stays "pending" until C7.

**Verification:**
- [x] Evaluated on at least three v1 stories (issues 8 to 12), in a fresh context that does not see `docs/traceability.md` until its proposal is written. The card compares the proposal with the matrix: cases it missed, cases nobody had, wrong layers.
- [x] Compared with the same request without the skill, so that the card shows what the skill adds.
- [ ] `pr-gate` is green.

**Dependencies:** 59

**Parent:** None

**Children:** None

**Files likely touched:**
- `.claude/skills/story-to-test-cases/**`
- `docs/ai-in-qa.md` (only this skill's section)

**Estimated scope:** S

**Notes:**
- Use `skill-creator`. A skill in an unmerged worktree may not be listed for the `Skill` tool: evaluate it with a fresh agent that is given the path of `SKILL.md`, and say so in the card.
- A useful missing case becomes a proposal in the card, not a test in this task.

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/95

**Done**
- `.claude/skills/story-to-test-cases/SKILL.md`, with the frontmatter block of `docs/ai-in-qa.md` and no change to its list, and four evaluation cases in `evals/` (#8, #12, #9 by number, and a v2 sorting story that is not built).
- The skill's section in `docs/ai-in-qa.md`: use, limits, evaluation, real run and 12 proposals, all `pending` until C7.

**For Task 62.** The input of `write-tests` is one row of the table, with its header. Its columns are ID, Case, Type, Criterion, Layer, Why this layer and Existing test. "To write" lists the rows marked `partly` or `none`.

### How it was evaluated

- `claude -p` 2.1.355 (Sonnet) in two throwaway worktrees without `tasks/`, `docs/ai-in-qa.md` or `evals/`: one with the skill and one without. Claude Code ran the skill itself, forked and with its limits, so no agent had to be given the path of `SKILL.md`. Same request in both; without the skill, one more line asked for the cases before opening the matrix or the tests.
- The order was checked in the log of each run. In the three v1 stories, the final skill sent its cases as a message before it opened `docs/traceability.md`, a test or the code. In the sorting story it did not.
- One run per case and version. The last reply of the final cart run was lost to the usage limit after the skill had returned its whole result, so that case was graded on what the skill returned.
- Limits: a temporary skill with this frontmatter and a fake `gh`. `gh pr merge` (with and without arguments), `gh issue new`, `create`, `close` and `comment`, and `git push` were denied. The log has only `gh run view` and `gh issue view`.

### The skill changed twice

1. The first version wrote its cases before looking in only one of three v1 stories, and the conversation shortened its table until it was useless for `write-tests`. Now the cases go in a visible message, the result asks to be shown whole, and the description says to pass the whole story.
2. The second version counted a frontend test with a fake API as covering a backend rule (stock 0), and put the default and maximum page size one layer too high. Both have a rule now, and the final runs got them right.

### Proposal against the matrix (final version, cases written before opening it)

| Story | Scenarios with a case | Cases it missed | Cases nobody had | Wrong layers |
|---|---|---|---|---|
| #8 | 8 of 8 | None that the story asks for. "Try again" and the link to the last page came back as questions | `size=1` over HTTP; error message with HTML (added after reading the code); start of a page with a capped size (little value) | Order of the catalogue: proposed as a slice, a unit test is enough. Walking the pages: proposed as `@DataJpaTest`, the project has it at the service layer; both can catch it |
| #9 | 7 of 7 | None | Price `20` on the detail (little value). The second version also found the error message with HTML on the record page | None |
| #12 | 10 of 10 | The cart page: changing, removing and typing a wrong quantity, and the message of an empty cart. Also the database constraint on the quantity, and the total in the golden path | **Stock 0 can be added**; a unit test for the count of the header on the record page (little value: two browser tests check it, and the skill missed the smoke one); repeating a change of quantity and the total of the first add (little value) | Random id and order of the lines: proposed at the service layer, `@DataJpaTest` is enough |

Every case in "nobody had" was confirmed by reading the tests. None was written: they are proposals 1 to 9 in the document.

### With and without the skill

| Case | With | Without |
|---|---|---|
| #8 | 7/7 | 5/7 |
| #12 | 7/7 | 4/7 |
| #9 | 6/6 | 3/6 |
| Sorting | 6/8 | 4/8 |

- The skill wins on the shape of the result (one table, one test per row, criterion), on cases that do not start from the code, and on questions. Without it, the answer about #9 pointed to a list of cases that it never showed.
- It does not win on finding gaps: Claude alone also found stock 0 and the price change, and three small ones that the final skill missed (`?id=007` and HTML in the API's text on the record page, and the order after a record is updated).
- The checks were written knowing the conventions, so they favour the skill. The point above is the fairer comparison.

**Tests:** no code changed. `node .github/scripts/traceability-check.mjs` passes. The other suites are left to `pr-gate`.

**Skills used**
- `anthropic-skills:skill-creator`: runs with and without the skill, two rounds of changes from the results, and its format for the cases. Its viewer was not used (it needs Python).
- `test-driven-development`: the cases and the runs without the skill came before `SKILL.md`, and each change answers a failure seen in a run.
- `documentation-and-adrs`: section written in the structure the document sets, with the limits of the evaluation.

**Remaining issues**
- With a feature that is not built, the skill may look at the repository before it writes its cases (every version did, in one run each).
- `docs/traceability.md` does not show the stock 0 gap. Whether to add the test is proposal 1.
- For the orchestrator: parallel workers share one scratch folder. Another task replaced a script of this one during the evaluation, without damage. Each worker needs its own subfolder.

## Handoff (2026-12-24, round 2)

- **Finding 1 (proposal 3):** corrected in the document and in the table above. No unit test checks the count on the record page; the smoke test and a nightly browser test do. The document also lists the missed smoke test under "What it got wrong".
- **Finding 2 (proposal 2):** the proposal now names `docs/openapi.yaml`. The question stays right, because the story leaves it open.
- **Finding 3:** three small gaps, not two, in the document and in this card.
- **Optional (proposal 6):** added.
- **Other proposals checked again** by searching all the test folders, not only the file that the skill named. Proposal 4 is now more exact: no test repeats a change of quantity. Proposals 1, 5 and 7 to 12 needed no change.
- `origin/main` (#94) is merged. `SKILL.md` and `evals/` did not change, so nothing was evaluated again. `traceability-check.mjs` passes.
- **Skills used in this round:** none invoked again; the three of round 1 were still loaded.
