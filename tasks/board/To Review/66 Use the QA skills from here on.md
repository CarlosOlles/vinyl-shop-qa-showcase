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
- [ ] `pr-gate` is green.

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
