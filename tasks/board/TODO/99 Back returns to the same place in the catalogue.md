# Task 99: Back returns to the same place in the catalogue

**Priority:** LOW

[tag:phase-4] [tag:bugfix] [tag:frontend] [tag:S]

**Description:** A shopper who opens a record far down the list and goes back finds the list at the top when the browser reloads the page. Found by `explore-feature` at C7 and reproduced by hand: the position was 4666 before and 0 after.

**Acceptance criteria:**
- [ ] After opening the last record of a page and going back with a reload, that record is in view again.
- [ ] Opening another page of the catalogue, or applying a filter, still starts at the top.
- [ ] When the browser restores the page from memory, its own position stays.
- [ ] A UI E2E test fails without the fix. Only a browser has history and scroll positions.

**Verification:**
- [ ] `npm --prefix frontend test`, `run lint` and `run typecheck` pass.
- [ ] Every Playwright test passes against the stack, and the new one passes with `--repeat-each=20`.
- [ ] `pr-gate` is green.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/pages/catalogue.ts` and its test
- `e2e/tests/navigation.spec.ts`

**Estimated scope:** S

**Notes:**
- Probable cause: the list is filled in after the request, too late for the browser to restore the position.
- The fixture `goBackWithReload` already exists.
