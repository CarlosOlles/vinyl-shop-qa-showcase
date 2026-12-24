## Review report (2026-12-24, round 2): APPROVED

Reviewed `8fd8d05` (PR #102), up to date with `main`. No blocking issues. Only "Summary" in `docs/ai-in-qa.md` and this card changed since round 1.

- **Finding 1, mixed versions: fixed.** The summary now names the three totals that join runs of different versions, with the 28 of 35 of the first `fix-broken-test`. The numbers match the sections and cards 62, 64 and 65: 8 + 27 checks, the two unit cases of `write-tests`, and two of the eight results of `triage-failure`. "What has not been tested" says that four of the eight cases of `fix-broken-test` and of `triage-failure` have run with the final text, and that is right.
- **Finding 2, the 50 proposals: fixed.** The text says that `explore-feature-3` came from a run without the skill.
- **Findings 3 and 4, optional: also done.** The requests are "almost the same", and the line for `gh skill` is in the list of what has not been tested.
- Only owned paths differ from `main`, and there are no secrets.

**Tests:** `traceability-check.mjs` passes, no relative link is broken, and the six frontmatters parse. The Gradle and npm suites were not run locally, because no code changed. The pull request is merged only if `pr-gate` is green on the final commit.

**Skills invoked:** none new in this round. In round 1: `documentation-and-adrs`, `anthropic-skills:skill-creator`; `code-review-and-quality` preloaded.

---

## Review report (2026-12-24, round 1): CHANGES_REQUESTED

Reviewed `2d25f85` (PR #102), up to date with `main`, clean working copy, `pr-gate` green. The numbers add up and the documents fit together. The summary, which is what most readers will read, needs two corrections. Both are in `docs/ai-in-qa.md`, "Summary".

### Required

1. **The summary hides that several totals mix versions of a skill.** It says that "the final results come from one run per case", so a reader takes 35 of 35 or 30 of 30 as the result of the skill that is in the repository. The sections say otherwise:
   - `fix-broken-test`: of the 35 checks, 27 come from the first version and 8 from the two repeats (card 65). Alone, the first version had 28 of 35. With the two repeats of the review, only four of the eight cases have run with the final text.
   - `write-tests`: the two unit cases ran only with the first version.
   - `triage-failure`: only two of the eight results in the table are from the final text. The review repeated two more.

   This is a weak point of the evaluation, and a reader of the summary cannot see it. It is also missing from "What has not been tested".
   **Fix:** correct the sentence in "These numbers flatter the skills" and say there that these three totals join runs of different versions, with the 28 of 35 of the first `fix-broken-test`. Add to "What has not been tested" that some cases have not run with the final text.
2. **"The skills made 50 proposals" is not true.** The table has 50 rows, but `explore-feature-3` "came from a run without the skill" (its own row, and card 61).
   **Fix:** for example, "The tables below have 50 proposals. One came from a run without the skill, and 5 were wrong or at the wrong layer."

### Optional

3. "The same requests also ran without the skill" has exceptions that the sections give: `server-not-approved` did not run without it, and in `story-to-test-cases` and in the API case of `write-tests` the two requests were not identical. "Almost the same requests" or a short clause is enough.
4. The summary could say that no skill has run with the line for `gh skill`. Today only the frontmatter section and the ADR say it.

### Checked, no problem

- **Totals, counted again** from the section tables, the files in `graders/` and the cards: 26 and 16 of 28; 22 and 10 of 22 (6+7+6+3 and 3+3+3+1); 30 and 24 of 30; 24 and 17 of 24 (7+5+6+6 and 5+4+4+4); 37 and 36 of 38; 35 and 18 of 35. All are right, and the size of every case is its number of graders.
- **Proposals:** 50 rows, all `pending`. The five wrong ones are `story-to-test-cases-10`, `-11` and `-12`, `explore-feature-13` and `write-tests-7`.
- **Other weak results** are visible in the summary: little gain of `review-test-pr` and `triage-failure`, tests of `write-tests` that are not better, one mistake per skill, the MCP that was never approved, and the slower runs.
- **README:** the cart example (2 copies, then 7) matches the section and card 61, and the mistake of `fix-broken-test` matches card 65.
- **Frontmatter:** the six files parse with `yaml` without errors or warnings, with seven fields each. The document has 35 denied entries and every skill has all of them, except `mcp__*` in `explore-feature`, as documented. The new pattern matches `gh skill` and `gh skills`, with and without arguments, and none of seven read commands of `gh`. The help of `gh skill` confirms the alias and `publish`.
- **Future work:** no document speaks of the skills as future work. The plan of the project keeps its original text, as it should.
- **Links:** 73 relative links and anchors in the five documents, none broken.
- Only owned paths changed, and there are no secrets. The skill record is complete, and leaving out `test-driven-development` is right, because no behaviour changed.

**Tests:** `node .github/scripts/traceability-check.mjs` passes (178 references, 45 scenarios). The Gradle and npm suites were not run locally, because no code changed. No nested `claude -p` was started.

**Skills invoked:** `documentation-and-adrs`, `anthropic-skills:skill-creator`; `code-review-and-quality` preloaded.

---

# Task 66: Use the QA skills from here on

**Priority:** MEDIUM

[tag:phase-3] [tag:ai] [tag:docs] [tag:S]

**Description:** The plan says the six skills are "used from here on". This task makes that part of the workflow and shows the skills to a visitor of the repository.

**Acceptance criteria:**
- [x] `CLAUDE.md` says in a few lines which QA skill to use for which work, and `docs/ai-assisted-development.md` says how the worker and reviewer agents use them. No document speaks of the skills as future work.
- [x] The README has a short section on AI in QA: the six skills, one real example, the limit that a person decides, and a link to `docs/ai-in-qa.md`.
- [x] `docs/ai-in-qa.md` reads as one document: no empty sections, the same format in all of them, and a summary of what the skills got right and wrong, with the numbers of the evaluations.

**Verification:**
- [x] Every statement about a skill matches its `SKILL.md`, and every example matches the card it comes from.
- [x] Every relative link in the changed documents resolves, and `node .github/scripts/traceability-check.mjs` passes.
- [x] `pr-gate` is green.

**Dependencies:** 60, 61, 62, 63, 64, 65

**Parent:** None

**Children:** None

**Files likely touched:**
- `CLAUDE.md`, `README.md`
- `docs/ai-assisted-development.md`, `docs/ai-in-qa.md`

**Estimated scope:** S

**Notes:**
- Show the failures too: a skill that was wrong and corrected is more convincing than six perfect ones.

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/102

**Done**
- `docs/ai-in-qa.md`: a summary at the start (checks with and without each skill, what was right, wrong and not tested), a total in every evaluation, and the `write-tests` section in the same format as the others.
- `CLAUDE.md`: which skill for which work, in a few lines. `docs/ai-assisted-development.md`: how the worker and the reviewer use them, and no more text about them as future work.
- `README.md`: section "AI in QA", with a real finding of `explore-feature` and a mistake of `fix-broken-test`.
- `gh skill` denied in the shared list of the document and in the six skills, with a note in ADR 0009. It was necessary: `gh skill publish --help` says that it creates a release, and the ADR said that the list covers releases. The whole group is denied, like `gh repo`, because no skill needs it.

**Where the numbers come from**
- Cards 60 (26 and 16 of 28), 62 (30 and 24 of 30), 64 (37 and 36 of 38) and 65 (35 and 18 of 35) give the totals.
- Cards 61 and 63 give none, so I added up the tables of the document: 22 and 10 of 22 (6+7+6+3 and 3+3+3+1; `server-not-approved` is left out because it never ran without the skill), and 24 and 17 of 24 (7+5+6+6 and 5+4+4+4). The sizes match the files in `graders/`.
- The 50 proposals and the 5 wrong ones were counted by a script. All 50 are still `pending`.
- `fix-broken-test`: the two repairs of the review of 65 are in the document (4 of 4 and 5 of 5), with what they do not test. "19 times as long" is now 18, as that review found.
- From the review of 61: `server-not-approved` ran with the first version, and two runs without the skill read the card.

**Checks**
- The frontmatter of the six skills and the block of the document parse with `yaml` (npm) without errors or warnings. Seven fields in each. The document has 35 denied entries, and every skill has all of them, except `mcp__*` in `explore-feature`, as documented.
- The patterns were applied by a script: `gh skill publish` (with and without arguments), `gh skills publish` and `gh skill install` match, and nine `gh` reads that the skills use do not.
- 83 relative links and anchors in the five documents, none broken. `traceability-check.mjs` passes. No code changed, so the other suites are left to `pr-gate`.

**Not checked:** no skill has run with the new line in Claude Code, because this task starts no nested `claude -p`. The document and the ADR say so. C7 can check it when it tries the limits.

**Already there:** that `claude -p` loads `.mcp.json` without asking was in the `explore-feature` section. It is now also in "How a skill is evaluated" and in `CLAUDE.md`.

**Skills used**
- `documentation-and-adrs`: each number and claim of the summary compared with its card, limits kept, and the ADR extended with a dated note.
- `context-engineering`: `CLAUDE.md` got only what every session needs, with a link for the rest.
- `code-simplification`: one pattern for the whole `gh skill` group instead of one per command, and the `write-tests` section brought to the common format without changing what it says.
- Skipped: `test-driven-development`, because no behaviour of the shop or its tests changes.

## Handoff (2026-12-24, round 2)

Only the "Summary" of `docs/ai-in-qa.md` and this card changed. `README.md` and `CLAUDE.md` do not repeat the totals or the number of proposals, so they stay as they were.

- **Finding 1:** the summary says which three totals join versions, with the 28 of 35 of the first `fix-broken-test`. "What has not been tested" names the cases that have not run with the final text, `server-not-approved` included (review of 61).
- **Finding 2:** 50 proposals in the tables, one of them from a run without the skill, and 5 wrong or at the wrong layer. This also corrects "The 50 proposals" of round 1.
- **Optional, both done:** "almost the same requests", and that no skill has run with the line for `gh skill`.

**Checks:** the new sentences were compared with cards 61, 62, 64 and 65. `traceability-check.mjs` passes and no relative link is broken. No evaluation was repeated.

**Skills used in this round:** none invoked again; `documentation-and-adrs` was still loaded and its prose review was followed.
