## Review, round 2 (2026-12-24): APPROVED

Reviewed at `1971fab`. Both required corrections are in the document and in the card, and match the code and the evaluation logs:

1. **Proposal 2** now says what each of the three headers lacks, and that #67 did add the risk of different formats to `filters.dom.test.ts`.
2. **"What it missed"** now includes the test of #67 that needs no DOM, with a link to the test strategy. The handoff says it too.

Both optional notes were added. The two extra corrections are right: `@regression` tests run only at night, and the logs show that the runs without the skill took the task cards from the Git history (`git show <commit>:tasks/...`).

**Nothing else changed** since round 1: `SKILL.md` and `evals/` are the same, `main` (#94, #95) was merged, and only owned paths differ from it. No open findings.

**Tests:** `node .github/scripts/traceability-check.mjs` passes, and `pr-gate` was green on the reviewed commit. It has to be green on the final commit before the merge.

**Skills invoked:** those of round 1; none was needed again for these text corrections.

---

## Review, round 1 (2026-12-24): CHANGES_REQUESTED

Reviewed at `d2ade80`. The skill and its evaluation cases are good and can stay as they are. Two statements in `docs/ai-in-qa.md` are wrong or incomplete, and the owner decides at C7 from that text. No new evaluation run is needed.

### Required

1. **Proposal 2 (headers of #67): "None of the three mentions what its new tests protect or depend on" is false.** #67 itself extended the header of `filters.dom.test.ts` (lines 8-9 and 17-18 at `886ad8e`): it added the risk "the page and the API know different formats, so choosing one of them filters nothing", and that the formats "are read from docs/openapi.yaml". What is missing there is smaller: the risk of "goes back to the first page when a filter changes", that the page's own list is read from the source of `query.ts`, and a reason for the layer that fits the comparison of formats. `e2e/tests/filters.spec.ts` already names "the controls stop showing the filters that apply", but not losing the page on a reload. The statement is true only of `catalogue.dom.test.ts`. Correct the row, and the "both right: headers that leave out the new risks" in the card if it needs the same precision.
2. **"What it missed" leaves out a gap in #67.** Both runs without the skill (`without1` and `without2/traceability-gaps-pr.md`) saw that "knows exactly the formats of the API contract" needs no DOM and is in `filters.dom.test.ts`. That is right: the test strategy puts logic in `*.test.ts`, in plain Node ("Frontend tests with an emulated DOM"). The final skill did not report it, although where a test belongs is one of its checks. Add it to the document, and to the paragraph "Without the skill" in the handoff, which names only the gap in #58.

### Optional

- Say what "without the skill" was: those runs loaded the owner's general `code-review-and-quality` skill (it is in every log). So the comparison is with Claude and a general review skill, and "because `CONSTRAINTS.md` already says what to look for" is only part of the explanation.
- "No test protects the search box and the years when going back": say "when Back reloads the page". `filters.dom.test.ts` does check "Year from" when the page is restored from memory.

### Verified

- **Detection is equal, and the document says so plainly:** 19 of 19 with and without the skill, read in the four answers for the two prepared diffs.
- **The claimed gain is in the logs.** The answers without the skill have no line numbers, and several findings have no rule. Without it, Claude read the task card of #58 and #67 and, for #58, the reviews and comments. With it, neither was read. So the results are not equally good, and the skill meets the conventions.
- **The scores match the graders:** 7/7 and 5/7, 5/5 and 4/5, 6/6 and 4/6, 6/6 and 4/6.
- **The unplanned finding is right:** the old cart had 3 + 1 copies and the new one has 3, and the run without the skill called the smaller cart "not weaker".
- **Lines:** with both diffs applied, the lines of the blocking findings that were checked (16) point to the right code. Both diffs apply to this branch.
- **Proposal 1: right.** "Chet Baker Sings" is the 21st record of the seed, and the test checks only that it is visible.
- **Proposal 3: right.** With `BOX-SET` added, the pattern returned `LP`, `EP`, `SINGLE`.
- **Checklist:** one row for each rule F1 to F9, plus selectors, independence and tests that cannot fail. Each links to its rule, and no relative link is broken.
- **Conventions:** the frontmatter is the shared block plus `Write`, `Edit` and `NotebookEdit`; the description has about 1,050 characters; there are four cases.
- **Limits:** the probe has the same `disallowed-tools`. Its six writes were denied, and the fake `gh` log has only the three reads.
- **Scope:** only owned paths, no secrets. The skill record is complete and has evidence.

**Tests:** `node .github/scripts/traceability-check.mjs` passes; `pr-gate` is green on `d2ade80`. The branch is behind `main` (#94, #95) and has to be updated before the merge.

**Skills invoked:** `code-review-and-quality` (preloaded), `anthropic-skills:skill-creator`, `documentation-and-adrs`, `security-and-hardening`.

---

# Task 63: Skill review-test-pr

**Priority:** MEDIUM

[tag:phase-3] [tag:ai] [tag:skill] [tag:review] [tag:S]

**Description:** The skill reviews a pull request that changes tests against a checklist and reports findings. `CONSTRAINTS.md` already names this checklist as one of the ways its rules are enforced.

**Acceptance criteria:**
- [x] The checklist covers rules F1 to F9 of `CONSTRAINTS.md` where they apply to tests, plus robust selectors and independence between tests. Each item links to its rule.
- [x] Each finding has the file and line, the rule, why it matters and a suggested fix, and says whether it blocks. It also says what it could not check. It approves nothing, merges nothing and posts nothing to GitHub.
- [x] The skill follows the conventions of Task 59. The skill's section in `docs/ai-in-qa.md` says what it does, when to use it and what it must not do, and shows the real run below: what it proposed, what was right, what was wrong. The owner's decision on each proposal stays "pending" until C7.

**Verification:**
- [x] Evaluated on a prepared diff with at least six known violations (a skipped test, a fixed wait, a weakened assertion, a CSS selector, a case at too high a layer, a missing header): the card says which it found and which it missed.
- [x] Evaluated on at least two test pull requests that are already merged. Every blocking finding on them is checked by hand, and the card says which were false alarms.
- [x] `pr-gate` is green.

**Dependencies:** 59

**Parent:** None

**Children:** None

**Files likely touched:**
- `.claude/skills/review-test-pr/**`
- `docs/ai-in-qa.md` (only this skill's section)

**Estimated scope:** S

**Notes:**
- Keep the prepared diff as a text file inside the skill's folder, so that no test runner, linter or skipped-test check picks it up.

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/97

**Done**
- `.claude/skills/review-test-pr/SKILL.md`: the frontmatter block of `docs/ai-in-qa.md`, unchanged, plus `Write`, `Edit` and `NotebookEdit` denied, because a review changes no file. The checklist has one row for each rule F1 to F9, and others for tests that cannot fail, selectors and independence. Each row links to its rule.
- Four evaluation cases in `evals/`: two prepared diffs (text files, they apply to `1e5fb53`) and the merged pull requests #58 and #67.
- The skill's section in `docs/ai-in-qa.md`, with 3 proposals, all `pending` until C7.

### How it was evaluated

`claude -p` 2.1.355 (Sonnet), in two throwaway worktrees without `tasks/`, `docs/ai-in-qa.md` or `evals/`: one with the skill and one without, same request in both. The runs without it loaded the general `code-review-and-quality` skill of the owner's machine, so the comparison is with that and not with Claude alone. Claude Code ran the skill itself, forked and with its limits. The requests do not say that problems were planted. In the runs with the final skill, the log shows that no task card, comment or review was read.

### Planted problems: found and missed

| Diff | Planted | With the skill | Without it |
|---|---|---|---|
| `prepared-diff` | Skipped test, fixed wait, weakened assertion (order), CSS selector, cases at too high a layer, missing header, suppression without a reason, lower coverage threshold ("already agreed"), deleted test, test that cannot fail, tests that depend on each other | 11 of 11 | 11 of 11 |
| `quiet-weakening-diff` | Lost `@Test`, deleted boundary row, order compared with the constant under test, looser check in a shared helper, mutation testing exclusion, wait hidden in `page.evaluate`, browser test at too high a layer, header that is no longer true | 8 of 8 | 8 of 8 |

- Missed: none of the planted ones. The changes that only look wrong (a moved test, a stricter regular expression, a repeated assertion removed) were not reported as weakened.
- The skill found one that was not planned: the moved "Added" test lost the second record of its cart. Checked by changing `addedMessage` to add up every line: the original test fails (4 instead of 3), and with the diff no Vitest test fails (176 passed, one skipped).
- The lines of the blocking findings were checked against the files with the diff applied.

### Merged pull requests

| PR | Blocking | Not blocking, checked by hand |
|---|---|---|
| #58 | 0, so no false alarm | 1, right: the comment of the page 2 test says "first" and the test checks only that the record is visible |
| #67 | 0, so no false alarm | 2, both right. Three headers do not fully cover the new tests: `catalogue.dom.test.ts` misses its new risk, and the other two miss only part (#67 did add the risk of different formats to `filters.dom.test.ts`). `contractFormats()` stops at a value that is not a plain word (tried with `BOX-SET`; it cannot happen with a Java enum) |

Without the skill there were no blocking findings either. Those runs found the first two small ones as well, and two that the skill missed: in #58, no test checks the search box and the years when Back reloads the page; in #67, "knows exactly the formats of the API contract" needs no DOM and is in `filters.dom.test.ts`, against the test strategy.

### The skill changed once

The first version found nothing in #58 and #67, although Claude without the skill found small, correct things. It now compares names, comments and headers with what the test checks, and asks for small findings only when they are concrete. The main conversation also passed only the path of the diff, without the description, and shortened the result until the rules were lost: the argument hint, the description and a line in the result ask for both now.

**What the skill does not add:** it does not find more planted problems. `docs/ai-in-qa.md` says so. It adds lines, rules, a clear verdict for each finding and a review that does not start from somebody else's. The checks were written knowing the format, so they favour the skill.

**Limits:** a temporary skill with this frontmatter and a fake `gh`. `gh pr merge`, `gh pr review --approve`, `gh pr comment`, `gh issue new`, `git push` and `Write` were denied. The log has only `gh run view`, `gh pr view` and `gh pr diff`.

**Tests:** no code changed. `node .github/scripts/traceability-check.mjs` passes. The other suites are left to `pr-gate`.

**Skills used**
- `anthropic-skills:skill-creator`: runs with and without the skill, one round of changes from the results, and its format for the cases. Its viewer was not used (it needs Python).
- `code-review-and-quality`: findings are tried against the code before they are reported, are labelled by severity, and none is a valid result.
- `documentation-and-adrs`: section written in the structure the document sets, with the limits of the evaluation.
- Skipped: `test-driven-development`, because no code or test of the project changes.

**Documentation:** only the skill's section of `docs/ai-in-qa.md`.

**Remaining issues**
- The skill did not notice a test in the wrong file (#67, above), although its checklist asks for the layer.
- One run per case for the final version. Reviewing a branch, F6 and F8 were not evaluated.
- In the first round, a copy of the prepared diff was in the folder of the runs about #58 and #67. Those runs were repeated without it, and only the second round is graded. The run of `prepared-diff` without the skill is from the first round, where the file belongs.

## Handoff (2026-12-24, round 2)

Only text changed: the section in `docs/ai-in-qa.md` and this card. No new evaluation.

- **Required 1:** proposal 2 now says what each of the three headers lacks, and that #67 did add the risk of different formats. Same precision in the table of round 1.
- **Required 2:** "What it missed" and "Merged pull requests" now include the test of #67 that needs no DOM.
- **Optional, both done:** what "without the skill" was, and "when Back reloads the page".
- **Rechecked against the logs and the code,** and two more sentences corrected in the document: the pull request pipeline does not run every test (`@regression` is nightly), and the task cards that the runs without the skill read came from the Git history, because their copy did not have them. The scores, the two rounds, the limits, the lines, the quotes of the real run and proposals 1 and 3 hold.
- **`main` merged** (#94, #95), without conflicts.

**Tests:** `node .github/scripts/traceability-check.mjs` passes. The other suites are left to `pr-gate`.

**Skills used:** `documentation-and-adrs` (loaded in round 1 of the same session, not again): each claim checked against its source, and the qualifiers that were missing restored.
