# Task 63: Skill review-test-pr

**Priority:** MEDIUM

[tag:phase-3] [tag:ai] [tag:skill] [tag:review] [tag:S]

**Description:** The skill reviews a pull request that changes tests against a checklist and reports findings. `CONSTRAINTS.md` already names this checklist as one of the ways its rules are enforced.

**Acceptance criteria:**
- [ ] The checklist covers rules F1 to F9 of `CONSTRAINTS.md` where they apply to tests, plus robust selectors and independence between tests. Each item links to its rule.
- [ ] Each finding has the file and line, the rule, why it matters and a suggested fix, and says whether it blocks. It also says what it could not check. It approves nothing, merges nothing and posts nothing to GitHub.
- [ ] The skill follows the conventions of Task 59. The skill's section in `docs/ai-in-qa.md` says what it does, when to use it and what it must not do, and shows the real run below: what it proposed, what was right, what was wrong. The owner's decision on each proposal stays "pending" until C7.

**Verification:**
- [ ] Evaluated on a prepared diff with at least six known violations (a skipped test, a fixed wait, a weakened assertion, a CSS selector, a case at too high a layer, a missing header): the card says which it found and which it missed.
- [ ] Evaluated on at least two test pull requests that are already merged. Every blocking finding on them is checked by hand, and the card says which were false alarms.
- [ ] `pr-gate` is green.

**Dependencies:** 59

**Parent:** None

**Children:** None

**Files likely touched:**
- `.claude/skills/review-test-pr/**`
- `docs/ai-in-qa.md` (only this skill's section)

**Estimated scope:** S

**Notes:**
- Keep the prepared diff as a text file inside the skill's folder, so that no test runner, linter or skipped-test check picks it up.
