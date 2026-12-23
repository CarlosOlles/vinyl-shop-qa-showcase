# Task 62: Skill write-tests

**Priority:** MEDIUM

[tag:phase-3] [tag:ai] [tag:skill] [tag:tests] [tag:M]

**Description:** The skill writes tests that follow the repository's conventions: page objects, fixtures, tags, state prepared through the API, header, and the lowest layer that can catch the case.

**Acceptance criteria:**
- [ ] Given a case and its layer (the output of `story-to-test-cases`), it writes the test in the right module, runs it, and proves that it can fail by breaking the behaviour locally and undoing it.
- [ ] It covers the five kinds of test of the repository (backend, frontend unit, contract, API and UI) by pointing to the conventions and to one good example of each, and it questions a layer that is too high.
- [ ] The skill follows the conventions of Task 59. The skill's section in `docs/ai-in-qa.md` says what it does, when to use it and what it must not do, and shows the real run below: what it proposed, what was right, what was wrong. The owner's decision on each proposal stays "pending" until C7.

**Verification:**
- [ ] Evaluated by writing again, in throwaway worktrees, at least one existing test each of a backend, an API and a UI scenario, after removing the original. The card compares both: assertions, layer, conventions broken. None of this is merged. The skill's section in `docs/ai-in-qa.md` says which of the five kinds of test were not evaluated.
- [ ] The lint and the tests of the module pass with what the skill wrote, with no correction by hand, or the card lists the corrections.
- [ ] `pr-gate` is green.

**Dependencies:** 59, 60

**Parent:** None

**Children:** None

**Files likely touched:**
- `.claude/skills/write-tests/**`
- `docs/ai-in-qa.md` (only this skill's section)

**Estimated scope:** M

**Notes:**
- If Tasks 60 or 61 found a real gap that is worth closing, propose it as a new card. This task merges no new tests.
