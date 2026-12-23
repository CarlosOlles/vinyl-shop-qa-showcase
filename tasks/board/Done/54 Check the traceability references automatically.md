# Task 54: Check the traceability references automatically

**Priority:** LOW

[tag:phase-1] [tag:ci] [tag:testing] [tag:S]

**Description:** Proposed by checkpoint C6 and accepted by the owner on 2026-12-23. `docs/traceability.md` links the 45 acceptance scenarios to tests by file and name, and nothing checks those references: a renamed or deleted test leaves a wrong one unnoticed. C6 checked them once with a throwaway script (178 references, all correct).

**Acceptance criteria:**
- [x] A script in `.github/scripts/` fails when a reference in `docs/traceability.md` names a file or a test that does not exist, and says which one.
- [x] It also fails when the summary table does not match the detailed tables.
- [x] It runs on every pull request, in `pipeline-checks`, without installing anything.
- [x] `docs/traceability.md` no longer says that nothing checks the references.

**Verification:**
- [x] The unit tests of the script pass, and failed before it existed.
- [x] Renaming a listed test in a scratch branch makes the check fail with the name of that test.

**Dependencies:** 34, 38, 48

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/scripts/` (new script and its test)
- `.github/workflows/pr.yml`
- `docs/traceability.md`, `CLAUDE.md`

**Estimated scope:** Small

## Handoff (round 1)

**Pull request:** [#87](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/87)

**What changed**

- `.github/scripts/traceability-check.mjs`: plain Node, no dependencies. It checks that every file linked in `docs/traceability.md` exists, that every test named in the detailed tables is written in its file, and that the summary table has the numbers of the detailed ones. It prints every problem at once.
- `.github/scripts/traceability-check.test.mjs`: 27 unit tests.
- `.github/workflows/pr.yml`: one more step in `pipeline-checks`. It needs no install or build.
- `docs/traceability.md` and `CLAUDE.md`: what is checked, the local command, and what stays with the review.

**Decisions**

- **It reads the test sources, not the reports.** Reports would need every suite to run first, and the JUnit name of a parameterised case does not say which method it comes from.
- **What it cannot read is a problem.** A row or a layer in another format fails, because skipping it would leave its tests unchecked.
- **Only tests that run count.** Helper methods, `describe` blocks, `test.step`, `it.skip` and commented-out tests are not accepted.

**Tests and results**

- Red first: the test file failed with `ERR_MODULE_NOT_FOUND` before the script existed.
- `node --test .github/scripts/*.test.mjs allure/*.test.mjs`: 121 of 121 passed, 27 of them new.
- Real document: 178 references in 45 scenarios, all correct. The same number as in checkpoint C6.
- Each of the 160 distinct tests in the document was renamed, one at a time, in a temporary copy: all 160 were reported by name.
- In the working copy, each reverted afterwards, with exit code 1 every time:
  - `newCartIsEmptyWithZeroTotal` renamed: `"Empty cart": there is no test "newCartIsEmptyWithZeroTotal" in app/src/test/.../CartTest.java`
  - `search.spec.ts` moved away: `The file e2e/tests/search.spec.ts does not exist`
  - API count of #8 changed from 3 to 4: `Summary table: the detailed tables give "| [#8 ...] | 8 | 7 | 5 | 5 | 1 | 3 | 2 |"`
- `actionlint` was not run locally, because no Docker engine was running. It passed in `pipeline-checks` on the pull request, together with the new step.
- The application suites were not run: no application code or test changed.

**Limits**

- Two tests with the same title in one file cannot be told apart.
- The check does not compare the layer label with the kind of test, or the total of 45 in the introduction (also in the README) with the tables.
- `docs/test-strategy.md` needed no change: the check is described in the document it protects.

**Skills used**

- test-driven-development: the unit tests were written and seen failing before the script.
- incremental-implementation: script and tests first, then the pipeline step, then the documents, each verified.
- ci-cd-and-automation: the check went into the first and cheapest job, which `pr-gate` already requires.
- documentation-and-adrs: the outdated sentence was replaced, and the limits of the check are stated. No ADR: the decision is small and easy to reverse.
- Skipped: source-driven-development. No library or new action is used, only Node's built-in modules.

## Review report (round 1): APPROVED

Reviewed at `c3f91ab`, in a clean scratch clone. No blocking findings.

**Evidence**

- `node --test .github/scripts/*.test.mjs allure/*.test.mjs`: 121 of 121 passed. The check on the real document: 178 references, 45 scenarios, no problems, so no false failure today.
- `pipeline-checks` passed on the pull request, with `actionlint` and the new step.
- Each of the 160 distinct tests named in the document was renamed, one at a time: all 160 were reported with their name and file. They include nested, parameterised, `.test.ts` and `.spec.ts` tests.
- Each of these also failed with a clear message: a deleted file, a changed count, an empty document, summary rows removed, detailed tables emptied, indented, padded or without outer pipes, story headings in another format, a test commented out, `it.skip`.
- 13 mutations of the script: its unit tests caught 12 (the other is the third finding).
- Size: 125 lines of script and 243 of tests, similar to the scripts next to it. No dependency, no secret, nothing outside the owned paths.
- Documentation: `docs/traceability.md` and `CLAUDE.md` describe what the script does. The limits are stated.
- Skill record: complete, with evidence. The reason for skipping source-driven-development is valid.

**Findings, none blocking**

1. **Optional:** a story whose heading changes format and whose summary row is also removed is no longer checked, and the check passes. If this happens to all five stories it prints "is right: 0 test references". Either edit alone fails. Failing on 0 references would close the worst case.
2. **Optional:** `@Test void name()` on one line is not recognised, so a correct reference to it would fail. No test in the repository is written like that, and the failure is on the safe side.
3. **Nit:** no unit test covers the unescaping of quotes in TypeScript titles (`\'`): removing it leaves the unit tests green.
4. **FYI:** a test with `@Disabled` is accepted, unlike `it.skip`. `NoDisabledTestsTest` looks for those.

**Skills invoked:** code-review-and-quality, test-driven-development, ci-cd-and-automation, code-simplification.
