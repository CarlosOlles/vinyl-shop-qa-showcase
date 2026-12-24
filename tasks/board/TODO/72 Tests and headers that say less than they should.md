# Task 72: Tests and headers that say less than they should

**Priority:** LOW

[tag:phase-3] [tag:test] [tag:XS]

**Description:** Two small findings in merged pull requests. From `review-test-pr-1` and `review-test-pr-2` in `docs/ai-in-qa.md`, accepted by the owner at C7 on 2026-12-24.

1. In `navigation.spec.ts`, the comment says that "Chet Baker Sings" is the first title of page 2, but the test checks only that it is visible. A page that starts a few records early would pass.
2. The headers of three files do not name all the risks that their tests cover since pull request #67.

**Acceptance criteria:**
- [ ] `navigation.spec.ts` checks that the first title of page 2 is "Chet Baker Sings". It was seen failing with the shop broken so that page 2 starts early.
- [ ] The header of `catalogue.dom.test.ts` names the risk of an error status shown as records or as nothing.
- [ ] The header of `filters.dom.test.ts` names going back to the first page and that the page reads its list from `query.ts`, and gives a reason for the layer that fits the comparison of formats. The header of `e2e/tests/filters.spec.ts` names losing the page on a reload.
- [ ] No other assertion changes.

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
