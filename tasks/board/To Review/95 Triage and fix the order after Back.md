# Task 95: Triage and fix the order after Back

**Priority:** MEDIUM

[tag:phase-4] [tag:triage] [tag:bug] [tag:S]

**Description:** The nightly is red because of the bug of Task 94. Follow `docs/triage-guide.md` from the failed run to the fix, as if nobody knew the cause.

**Acceptance criteria:**
- [x] `triage-failure` runs on the failed nightly in a context that does not know about the bug. The card compares its answer with the real cause.
- [x] After the owner's yes, a bug issue exists with the fields of the form and the label of its category.
- [x] The fix closes the issue, and the test that failed passes again without changes. If a lower layer could have caught the bug, it has a test now, seen failing before the fix.
- [x] `docs/bug-log.md` has its row, with the time from the merge to the failed run.

**Verification:**
- [ ] A nightly on `main` after the fix is green, and the card has its link.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 94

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

**The owner answered in chat, before the nightly ran: "yes, create the issue and start the nightly after the fix".** So this card did not stop with `NEEDS-OWNER`. Issue [#156](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/156) was opened after the triage, with `bug` and `triage: product`. The orchestrator starts the nightly once the fix is merged and the pipeline on `main` has passed.

## Blind triage (2026-12-27)

**Result: right.** One product bug, high confidence, caused by #155, with the exact missing line. The comparison with the real cause is in [`docs/ai-in-qa.md`](../../../docs/ai-in-qa.md#a-second-bug-that-the-nightly-caught).

**How it was isolated**
- **Session:** a new `claude -p --strict-mcp-config --model claude-opus-5-6` (2.1.358) that started with `/triage-failure`, the number of the run and where the evidence was. It could use only the tools to read and `git log`, `git show` and `git diff`. One command that joined others was refused, and it went on without it.
- **Files:** the tree of `cc42b9b` without `tasks/`, the plan, `docs/simulated-bugs.md`, the bug log, the post-mortem, ADR 0010, `docs/ai-in-qa.md`, the `evals/` of the skills, `.mcp.json` and the images of the first bug. The lines about simulated bugs were taken out of the other documents, with the README story.
- **History:** a new repository without a remote: the last green nightly (`1c4c60a`), #154 and #155, with neutral messages.
- **Evidence:** logs, raw results and stories, downloaded before. The commit message was taken out of `results.json`, where Playwright writes it in three places: the metadata of the run and of each project. The HTML report, the traces and the videos were left out.
- **Check afterwards:** it read only the copy and the evidence, and "bug on purpose" and "simulated bug" appear nowhere in its record. The copy is deleted.

**Limits:** it ran nothing. The copy had only one change of code to suspect, and the diff of #155 deletes the comment that describes the bug. The rest of the disk was not blocked, only checked afterwards.

## Handoff, round 1 (2026-12-27)

- **State:** ready for review. The nightly after the merge is still open, and its link goes in this card.
- **Fix:** `frontend/src/components/filters.ts` is again as before #155: `sortSelect` uses `filterSelect`, which sets `autocomplete="off"`.
- **Lower test:** `filters.dom.test.ts` "tells the browser not to put back the old value of any control on Back", unit. It checks the attribute on the seven controls, so it runs on every pull request. Before the fix it failed only for "Sort by". It cannot see what the browser does with the attribute: that stays in `filters.spec.ts`. It reads the property, because jsdom has no `autocomplete` attribute on a select.
- **Before the fix, locally:** `filters.spec.ts` "going back keeps the order in the records and in the control" failed with the message of the nightly; unit tests 298 of 299.
- **After the fix**
  - Frontend: lint and types pass; 299 of 299 unit tests, 97.92% of lines.
  - Against the packaged shop, in its own Compose project: `apiRegressionTest` 44 of 44, `npm --prefix e2e test` 24 of 24, and the test that had failed 5 of 5 more times. No file of `api-tests/` or `e2e/` changed.
  - `traceability-check.mjs` passes.
  - Not run locally: the backend, contract, mutation and backend coverage checks. The pull request runs the first two.
- **Time to detection:** merged 2026-12-26 16:29:27 UTC; `e2e` failed on 2026-12-27 at 07:08:04: 14 h 38 min.
- **Documents:** the row of the bug log, `docs/ai-in-qa.md`, `docs/traceability.md` and card 94, which comes from its worktree and goes to `Done` as card 92 did in #153.
- **Pending for the owner:** the proposals `triage-failure-11` and `12`.
- **Not done, outside the files of this task:** the boxes of 94 and 95 in `tasks/plan.md`, and section 6 of the plan, which still says that this bug was not tried.
- **Skills used:** `triage-failure` (in the blind session), `debugging-and-error-recovery` (failure repeated before the fix and gone after it), `test-driven-development` and `write-tests` (the unit test seen failing before the fix), `playwright-best-practices` (repeated runs without retries), `frontend-ui-engineering` (no design change; checked with the project's own tools), `documentation-and-adrs`, `git-workflow-and-versioning`.
- **Skills not used:** `fixing-accessibility`: names, roles and focus do not change.
