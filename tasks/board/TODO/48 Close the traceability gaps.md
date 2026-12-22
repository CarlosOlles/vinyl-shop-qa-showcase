# Task 48: Close the traceability gaps

**Priority:** LOW

[tag:phase-1] [tag:quality] [tag:frontend] [tag:S]

**Description:** The traceability matrix (Task 38) shows a test for each of the 45 v1 scenarios, but lists six details that no test checks. Test the five that carry a real risk, each at the lowest layer that can catch it, and explain why the sixth stays as it is. They are missing tests, not known bugs.

**Acceptance criteria:**
- [ ] #8: the catalogue page shows its error state when the API answers with an error status such as 500.
- [ ] #10: changing a filter from page 2 goes back to the first page, and reloading a page that has filters keeps them.
- [ ] #10: applying a "from" year later than the "to" year in the form shows the error and does not change the list.
- [ ] #10: the format options on the page are compared with the formats of the API contract, so a format added on one side only fails a test.
- [ ] #12: the cart survives a browser reload with two records and a changed quantity.
- [ ] #8, a page cut off at 100 records, stays a documented gap: the seed has 66 records, and the limit itself is tested in the query and the response. `docs/traceability.md` says so.
- [ ] Each new or extended test fails when its rule is broken on purpose. Existing tests are extended where that is enough; a browser test is used only for what needs a browser.
- [ ] `docs/traceability.md` is updated: the closed gaps are gone, and the new tests and counts are in the tables.

**Verification:**
- [ ] `npm --prefix frontend test -- --coverage`, lint and typecheck of `frontend/` and `e2e/`, and the whole Playwright suite pass.
- [ ] A test that finds a real bug stays red and is reported, not adapted.

**Dependencies:** 38, 47

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/**/*.test.ts`
- `e2e/tests/*.spec.ts`
- `docs/traceability.md`

**Estimated scope:** Small
