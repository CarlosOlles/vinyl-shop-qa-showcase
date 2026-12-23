# Task 66: Use the QA skills from here on

**Priority:** MEDIUM

[tag:phase-3] [tag:ai] [tag:docs] [tag:S]

**Description:** The plan says the six skills are "used from here on". This task makes that part of the workflow and shows the skills to a visitor of the repository.

**Acceptance criteria:**
- [ ] `CLAUDE.md` says in a few lines which QA skill to use for which work, and `docs/ai-assisted-development.md` says how the worker and reviewer agents use them. No document speaks of the skills as future work.
- [ ] The README has a short section on AI in QA: the six skills, one real example, the limit that a person decides, and a link to `docs/ai-in-qa.md`.
- [ ] `docs/ai-in-qa.md` reads as one document: no empty sections, the same format in all of them, and a summary of what the skills got right and wrong, with the numbers of the evaluations.

**Verification:**
- [ ] Every statement about a skill matches its `SKILL.md`, and every example matches the card it comes from.
- [ ] Every relative link in the changed documents resolves, and `node .github/scripts/traceability-check.mjs` passes.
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
