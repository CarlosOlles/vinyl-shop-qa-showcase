# Task 60: Skill story-to-test-cases

**Priority:** MEDIUM

[tag:phase-3] [tag:ai] [tag:skill] [tag:S]

**Description:** From a user story with acceptance criteria, the skill proposes test cases (positive, negative and boundary) and the pyramid layer of each one, with the reason. It only proposes: it writes no tests.

**Acceptance criteria:**
- [ ] Given a story (issue number or text), it returns a table with the case, its type, the acceptance criterion it covers, the lowest layer that can catch it and why, and whether an existing test already covers it.
- [ ] It lists what the story leaves open as questions, instead of inventing a requirement.
- [ ] The skill follows the conventions of Task 59. The skill's section in `docs/ai-in-qa.md` says what it does, when to use it and what it must not do, and shows the real run below: what it proposed, what was right, what was wrong. The owner's decision on each proposal stays "pending" until C7.

**Verification:**
- [ ] Evaluated on at least three v1 stories (issues 8 to 12), in a fresh context that does not see `docs/traceability.md` until its proposal is written. The card compares the proposal with the matrix: cases it missed, cases nobody had, wrong layers.
- [ ] Compared with the same request without the skill, so that the card shows what the skill adds.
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
