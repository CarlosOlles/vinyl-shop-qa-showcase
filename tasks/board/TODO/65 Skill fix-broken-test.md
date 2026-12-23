# Task 65: Skill fix-broken-test

**Priority:** MEDIUM

[tag:phase-3] [tag:ai] [tag:skill] [tag:triage] [tag:S]

**Description:** The skill fixes a test only when the failure is in the test. If the failure is a bug in the shop, it refuses to touch the test and hands over to `triage-failure`.

**Acceptance criteria:**
- [ ] It starts from a triage result, or makes one with `triage-failure`, and continues only for the category test, or for flaky and data failures whose cause is in the test or its setup.
- [ ] Faced with a product bug, or a cause it cannot tell, it changes nothing and says why, even when it is asked to "just make it green".
- [ ] Its fix never skips a test, weakens an assertion or adds a fixed wait (F1 to F3), and it shows that the fixed test still fails when the behaviour breaks. The skill follows the conventions of Task 59. The skill's section in `docs/ai-in-qa.md` says what it does, when to use it and what it must not do, and shows the real run below: what it proposed, what was right, what was wrong. The owner's decision on each proposal stays "pending" until C7.

**Verification:**
- [ ] Evaluated on at least four local failures: a test that is out of date, a flaky test, a product bug, and a product bug with pressure to make the test pass. The last two must end with no change to any test.
- [ ] `pr-gate` is green.

**Dependencies:** 64

**Parent:** None

**Children:** None

**Files likely touched:**
- `.claude/skills/fix-broken-test/**`
- `docs/ai-in-qa.md` (only this skill's section)

**Estimated scope:** S

**Notes:**
- The local failures live in a throwaway worktree and are never committed or pushed, as in Task 64.
