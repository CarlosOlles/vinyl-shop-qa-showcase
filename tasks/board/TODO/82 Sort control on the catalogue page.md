# Task 82: Sort control on the catalogue page

**Priority:** MEDIUM

[tag:phase-4] [tag:frontend] [tag:contract] [tag:M]

**Issue:** #131

**Description:** The shopper chooses the order on the catalogue page. The order lives in the address, like the filters and the page.

**Acceptance criteria:**
- [ ] A labelled control offers the orders of the API. It is part of the filter form: "Apply" shows the first page in that order and keeps the search and the filters, and "Clear" goes back to the default order.
- [ ] Changing page, reloading, sharing the address and going back keep the order, and the control always shows the order of the results.
- [ ] An unknown order in the address is ignored, as the filters do.
- [ ] The pact has a request with an order, and `frontend/pacts/` is regenerated.
- [ ] A UI E2E test covers what only a browser can show: the control after going back.

**Verification:**
- [ ] `npm --prefix frontend test`, `run lint` and `run typecheck` pass.
- [ ] `./gradlew contractTest` passes and leaves no difference.
- [ ] Every Playwright test passes against the stack, and the new one passes with `--repeat-each=20`.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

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
