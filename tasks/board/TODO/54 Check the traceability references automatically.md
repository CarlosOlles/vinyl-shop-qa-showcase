# Task 54: Check the traceability references automatically

**Priority:** LOW

[tag:phase-1] [tag:ci] [tag:testing] [tag:S]

**Description:** Proposed by checkpoint C6 and accepted by the owner on 2026-12-23. `docs/traceability.md` links the 45 acceptance scenarios to tests by file and name, and nothing checks those references: a renamed or deleted test leaves a wrong one unnoticed. C6 checked them once with a throwaway script (178 references, all correct).

**Acceptance criteria:**
- [ ] A script in `.github/scripts/` fails when a reference in `docs/traceability.md` names a file or a test that does not exist, and says which one.
- [ ] It also fails when the summary table does not match the detailed tables.
- [ ] It runs on every pull request, in `pipeline-checks`, without installing anything.
- [ ] `docs/traceability.md` no longer says that nothing checks the references.

**Verification:**
- [ ] The unit tests of the script pass, and failed before it existed.
- [ ] Renaming a listed test in a scratch branch makes the check fail with the name of that test.

**Dependencies:** 34, 38, 48

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/scripts/` (new script and its test)
- `.github/workflows/pr.yml`
- `docs/traceability.md`, `CLAUDE.md`

**Estimated scope:** Small
