# Task 82: Sort control on the catalogue page

**Priority:** MEDIUM

[tag:phase-4] [tag:frontend] [tag:contract] [tag:M]

**Issue:** #131

**Description:** The shopper chooses the order on the catalogue page. The order lives in the address, like the filters and the page.

**Acceptance criteria:**
- [x] A labelled control offers the orders of the API. It is part of the filter form: "Apply" shows the first page in that order and keeps the search and the filters, and "Clear" goes back to the default order.
- [x] Changing page, reloading, sharing the address and going back keep the order, and the control always shows the order of the results.
- [x] An unknown order in the address is ignored, as the filters do.
- [x] The pact has a request with an order, and `frontend/pacts/` is regenerated.
- [x] A UI E2E test covers what only a browser can show: the control after going back.

**Verification:**
- [x] `npm --prefix frontend test`, `run lint` and `run typecheck` pass.
- [x] `./gradlew contractTest` passes and leaves no difference.
- [x] Every Playwright test passes against the stack, and the new one passes with `--repeat-each=20`.
- [x] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green. *(The script passes. `pr-gate` runs on the pull request.)*

**Dependencies:** 81

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/state/query.ts`, `frontend/src/components/filters.ts`, `frontend/src/api/records.ts` and their tests
- `frontend/pacts/`
- `e2e/tests/filters.spec.ts`, `e2e/pages/catalogue-page.ts`
- `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- Browsers restore the value of a control on Back. The filters had that bug: see the comment of `going back keeps the filters in the form and in the next Apply`.

## Handoff (2026-12-25, round 1)

**Pull request:** [#139](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/139)

- **What it does:** the filter form has a "Sort by" select with the five orders of the API and "Default order". "Apply" opens the first page in that order and keeps the search and the filters. The order is in the address as `sort`, next to the filters, so the links to other pages, a reload, a shared address and Back keep it. An unknown value is dropped, and the filters next to it still apply.
- **How:** `sort` is a member of `RecordFilters`, because it goes wherever the filters go. `hasFilters` does not count it: with only an order, the page still says "The catalogue has 3 pages" and not "The results have".
- **Tests, at the lowest layer:** 13 new unit tests, 16 cases (`query`, `records`, `catalogue`, `filters.dom`, `catalogue.dom`), 1 pact interaction (`sort=PRICE_ASC`) and 1 browser test, `going back keeps the order in the records and in the control`. No existing test changed.
- **Seen failing:**
  - The unit tests before the code, except three: an unknown order (`query.test.ts`), an order that is not a filter (`query.test.ts`) and its message (`catalogue.test.ts`). These passed before the code, so I broke the code to see them fail.
  - The browser test without `autocomplete="off"` on this select: "Sort by" showed the year next to records in price order. No other test noticed. Its checks of the address and of the records were not seen failing.
- **Checks, after merging `main` with Task 83:**
  - `./gradlew build` and `./gradlew contractTest` pass, with no difference in `frontend/pacts/`.
  - Frontend: 244 of 244 unit tests, 97% of lines. Lint and type check are clean, also in `e2e/`.
  - Playwright: 22 of 22 against a stack of this branch (project `t82`, removed), and the new test 20 of 20 with `--repeat-each=20`.
- **Checked by hand in Chromium:** 320, 375 and 1280 pixels, with normal text and at 200%: no sideways scroll and no console errors. The control works with the keyboard. Back returns to the same place in a sorted list, and it shows the right order also when the browser restores the page from its memory.
- **Documentation:** `docs/traceability.md` has the 4 scenarios of the page, so #131 is complete with 10. No other document said something that stopped being true.
- **Skills used:**
  - `test-driven-development`: tests before the code, as above.
  - `incremental-implementation`: address and request, then the control, the pact and the browser test.
  - `frontend-ui-engineering`: the existing field, grid and styles; no new CSS.
  - `fixing-accessibility`: a native select with a visible label, which changes nothing until "Apply".
  - `playwright-best-practices`: locators by role and assertions that wait.
  - `story-to-test-cases`: 17 cases. Case 14 (reload with a choice not applied) was only checked by hand, because the same line protects it. Case 12 (each order in the pact) is replaced by a comparison with `docs/openapi.yaml`.
  - `write-tests`: the browser test.

### For card 92: which tests would notice a record repeated between pages of a sorted list

**Task 82 adds none.** Its unit tests use a fake API, the pact only checks the shape of the answer, and the browser test has six records on one page. The ones that would notice are from Task 81:

| Test | What it walks | Runs on |
|---|---|---|
| `RecordSortTest.orderCombinesWithTheSearchAFilterAndThePages` | search, filter and `PRICE_ASC`, 3 pages | **Every pull request** |
| `RecordSortTest.recordsWithTheSamePriceAndYearGoByTheOrderTheyWereAdded` | a filter and four orders, with equal values, 3 pages | **Every pull request** |
| `CatalogueServiceTest.chosenOrderReachesTheRepositoryWithTheFilterAndThePage` | nothing, but it fails if the service asks for another order, page or size | **Every pull request** |
| `CatalogueApiTest.walkingThePagesOfASortedFilterFindsEveryMatchOnceInOrder` | Rock LPs by `PRICE_DESC`, every page | Nightly |

This comes from reading the tests; I did not try the bug. A bug in every sorted and filtered list would be caught on the pull request.

### For card 91

The new unit test `offers exactly the orders of the API contract` compares the orders of the form with `docs/openapi.yaml`. If the bug renames a value and updates that file, this test fails too, at a lower layer than the pact. The pact only has `PRICE_ASC`, so its verification goes red only if that value is the renamed one.

### Decisions to review

- **"Newly added"** is the text of `NEWEST`. The story says "newest first", which can be read as the release year.
- **"Clear search and filters"** also appears when there is only an order. The story does not say it. The text is the same as before.

### Remaining issues

- At 320 pixels with the text at 200%, the closed select cuts the end of the longest options ("Price: high to l"). The open list shows them whole.
- The screenshot of the catalogue in `README.md` does not have the new control. Task 96 updates the README.

## Review (2026-12-25): APPROVED

No blocking findings. Checked again by the reviewer, on 2878cb2:

- Playwright: 22 of 22 against a stack of this branch (project `r82`, removed), and the new test 20 of 20 with `--repeat-each=20`.
- Frontend: 244 of 244 unit tests; lint of `frontend/` and `e2e/` clean.
- Three things broken on purpose, one at a time: the form without the order (2 tests fail), a wrong text for `PRICE_ASC` (3 fail) and the order not restored from memory (1 fails).
- Looked at 320 and 1280 pixels: no sideways scroll.
- The two decisions are accepted: "Newly added" cannot be read as the release year, and a list with only an order needs a way back to the default one.
