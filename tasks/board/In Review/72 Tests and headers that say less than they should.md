# Task 72: Tests and headers that say less than they should

**Priority:** LOW

[tag:phase-3] [tag:test] [tag:XS]

**Description:** Two small findings in merged pull requests. From `review-test-pr-1` and `review-test-pr-2` in `docs/ai-in-qa.md`, accepted by the owner at C7 on 2026-12-24.

1. In `navigation.spec.ts`, the comment says that "Chet Baker Sings" is the first title of page 2, but the test checks only that it is visible. A page that starts a few records early would pass.
2. The headers of three files do not name all the risks that their tests cover since pull request #67.

**Acceptance criteria:**
- [x] `navigation.spec.ts` checks that the first title of page 2 is "Chet Baker Sings". It was seen failing with the shop broken so that page 2 starts early.
- [x] The header of `catalogue.dom.test.ts` names the risk of an error status shown as records or as nothing.
- [x] The header of `filters.dom.test.ts` names going back to the first page and that the page reads its list from `query.ts`, and gives a reason for the layer that fits the comparison of formats. The header of `e2e/tests/filters.spec.ts` names losing the page on a reload.
- [x] No other assertion changes.

**Verification:**
- [ ] `npm --prefix e2e test` passes against the stack; the lint and the type check of `e2e` and `frontend` pass; `pr-gate` is green.

**Dependencies:** 32, 47, 48

**Parent:** None

**Children:** None

**Files likely touched:**
- `e2e/tests/navigation.spec.ts`, `e2e/tests/filters.spec.ts`
- `frontend/src/pages/catalogue.dom.test.ts`, `frontend/src/components/filters.dom.test.ts` (headers only)

**Estimated scope:** XS

**Notes:**
- Read each header against its tests as they are at that moment, because Task 71 may have changed two of them. Do not run both at the same time.

## Handoff (2026-12-24, round 1)

**Summary:** the page 2 test checks which record comes first, and three headers name the risks their tests already covered. No shop code changes.

**Files changed**
- `e2e/tests/navigation.spec.ts`: one assertion. The first title of page 2 must be "Chet Baker Sings".
- `e2e/tests/filters.spec.ts`, `frontend/src/pages/catalogue.dom.test.ts`, `frontend/src/components/filters.dom.test.ts`: header only.

**Seen failing:** in `CatalogueService.listRecords`, the offset was moved 3 records back, so page 2 still had 20 records but started early. The change was undone afterwards.

| Assertion | Broken shop | Restored shop |
|---|---|---|
| Old (`toBeVisible`) | passed | not run again |
| New (first title) | failed: expected "Chet Baker Sings", received "The Köln Concert" | passed |

**Checks:** against the stack, `npm --prefix e2e test` 16 of 16, and `navigation.spec.ts` five more times, 10 of 10. `npm --prefix frontend test` 199 of 199. `run lint` and `run typecheck` pass in `e2e` and `frontend`. `traceability-check.mjs` passes.

**Decisions**
- The new assertion replaces the visibility check instead of being added to it. `recordTitles` finds headings by role, which leaves out hidden ones, so the new check also needs the title to be shown.
- The first title is read with `recordTitles.first()` in the test, so no page object changes.

**Documentation:** none beyond the headers. No test was renamed, so `docs/traceability.md` stays as it is.

**Remaining issues:** none known. The result of `pr-gate` is on the pull request.

**Skills used**
- `test-driven-development`: the new assertion was seen failing with the shop broken, then passing with it restored (table above).
- `playwright-best-practices`: web-first assertion on a role locator, and repeated runs of the changed file.
- `documentation-and-adrs`: each header was read against the tests of its file and says why, not what.
- Skipped: `incremental-implementation` (one assertion and three comments).

**Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/112
