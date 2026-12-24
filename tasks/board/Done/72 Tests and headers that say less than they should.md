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
- [x] `npm --prefix e2e test` passes against the stack; the lint and the type check of `e2e` and `frontend` pass; `pr-gate` is green.

**Dependencies:** 32, 47, 48

**Parent:** None

**Children:** None

**Files likely touched:**
- `e2e/tests/navigation.spec.ts`, `e2e/tests/filters.spec.ts`
- `frontend/src/pages/catalogue.dom.test.ts`, `frontend/src/components/filters.dom.test.ts` (headers only)

**Estimated scope:** XS

**Notes:**
- Read each header against its tests as they are at that moment, because Task 71 may have changed two of them. Do not run both at the same time.

## Review report (2026-12-24, round 1): APPROVED

Reviewed: `1d6c0aa` merged with `main` (Task 70). `main` moved once more during the review (#110, Task 73, documentation) and was merged too.

**The new check**
- It is at least as strong as the old one, except for one detail covered elsewhere: it no longer proves that this title is a link. The next test in the file clicks a title link, and `catalogue.dom.test.ts` checks the address of one.
- It waits. `toHaveText` retries, and `allTextContents()` still runs only after the title and the count of 20. With the answer for page 2 delayed by 2 s, the test passes.
- It fails for the right reason. I built the shop with the offset moved 3 records back:

| Assertion | Broken shop | Correct shop |
|---|---|---|
| Old (`toBeVisible`) | passed | not run |
| New (first title) | failed: expected "Chet Baker Sings", received "The Köln Concert" | passed |

**Headers:** each was read against the tests of its file on `main`. Every risk they add has a test. No assertion changed other than the one in `navigation.spec.ts`.

**Checks run by the reviewer:** `npm --prefix e2e test` 16 of 16 and `navigation.spec.ts` five more times, 10 of 10, on a separate Compose project; `npm --prefix frontend test` 199 of 199; lint and type check of `e2e` and `frontend`; `traceability-check.mjs`. `pr-gate` was green on `1d6c0aa`; the merge waits for it on the final commit.

**Findings (none blocks)**
1. Optional, `filters.dom.test.ts`, "Why this layer": comparing two files needs no DOM either, so the reason rules out a browser but not a plain test such as `query.test.ts`. The test was already in this file, next to the one that applies each format, and moving it is outside this task.
2. Nit, same header: a format that only the page knows is not in the select; it can only come from an address such as `/?format=CD`. "Choosing one of them ... is refused" and "could not show" are therefore loose. The comment of the test has the exact cases.

**Skill record of the worker:** complete, with evidence for each skill.

**Skills used by the reviewer:** `code-review-and-quality` (preloaded), `review-test-pr` (0 blocking, 2 not blocking: the two above), `playwright-best-practices`.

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
