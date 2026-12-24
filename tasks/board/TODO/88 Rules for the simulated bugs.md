# Task 88: Rules for the simulated bugs

**Priority:** HIGH

[tag:phase-4] [tag:docs] [tag:triage] [tag:S]

**Description:** Agree how a bug is put into the shop on purpose before the first one. Two of the bugs in section 6 of the plan would no longer be caught where the plan says, because the tests have grown since it was written.

**Acceptance criteria:**
- [ ] A document says how a simulated bug is prepared, reviewed, merged, found, fixed and recorded, and how a reader tells it from normal work.
- [ ] It says who may merge a known bug into `main`: only with the owner's yes for that pull request.
- [ ] It forbids removing, weakening or leaving out a test to let a bug through, and closes the exception with the fix.
- [ ] Section 6 of the plan has the bugs that the owner chose, with the layer that really catches each one.

**Verification:**
- [ ] For each bug of v2, the card has the result of trying it in a throwaway worktree: which test fails first, and in which pipeline. For a bug in code that does not exist yet, it says so, and its own card checks it.
- [ ] `pr-gate` is green.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/triage-guide.md` or a new document next to it, `docs/bug-log.md` (its introduction)
- `vinyl-shop-qa-showcase-plan.md` (section 6)
- `CLAUDE.md` (one line)

**Estimated scope:** S

**Notes:**
- **Year without a lower bound:** the plan says that only a browser test catches it. Since Task 47, `filters.dom.test.ts` checks `/?yearTo=1960`, so the pull request would stop it.
- **Prices without two decimals:** the plan says that the contract catches it. `RecordControllerTest` already checks `"19.90"`, so a slice test would be first.
- **`>=` changed to `>`:** the nightly fails below 80% of killed mutants, and the shop is near 90%. One surviving mutant is in the report but does not turn the nightly red.
