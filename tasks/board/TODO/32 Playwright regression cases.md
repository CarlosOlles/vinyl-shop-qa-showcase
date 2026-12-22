# Task 32: Playwright regression cases

**Priority:** MEDIUM

[tag:phase-1] [tag:e2e] [tag:M]

**Description:** The `@regression` UI cases that genuinely need a browser. Variants of a rule that is already tested lower down are not repeated here: the UI keeps one representative case to prove the wiring, and the variants stay in the integration and unit tests (lowest layer first).

**Acceptance criteria:**
- [ ] Cases:
  - Search without accents finds the accented record (`camaron` → `Camarón`). This is the only search case: case, extra spaces, special characters, empty search and no results are covered by Task 20.
  - Combined filters that return nothing show the empty state.
  - Year range bounds: the form sends both bounds and the records on each bound are shown (inclusive).
  - Adding a record that is already in the cart shows one line with the quantity increased.
  - The cart persists after a reload and when moving between pages.
  - Back keeps the filters: filter the catalogue, leave the page and go back **with a page reload** (not a back/forward cache restore); the selects still show the applied values and the next Apply keeps them. It is the only automated guard for the bug found in the review of Task 26, because Vitest has no DOM there.
  - Back after a cart change shows the current cart: open the cart, follow a line to its record, add it again and go back **with a page reload** (not a back/forward cache restore); the quantity, the total and the header count are the new ones. Same check for the header count on the catalogue. It is the browser side of Task 45; the header that fixes it (`Cache-Control: no-store`) is tested in `CartControllerTest`.
  - "Try again": when the API request fails, the catalogue shows its error state, and the button loads the records once the API answers (found in the reviews of Tasks 25 and 31).
- [ ] Each test has a comment naming the edge case and the acceptance criterion (issue from Task 39) it comes from, and, for the search case, where the other variants are tested.
- [ ] Tests are independent and run in parallel.

**Verification:**
- [ ] With the Compose stack up: `npx playwright test --grep @regression` passes three times in a row with no flaky results.

**Dependencies:** 31

**Parent:** None

**Children:** None

**Files likely touched:**
- `e2e/tests/search.spec.ts`
- `e2e/tests/filters.spec.ts`
- `e2e/tests/cart.spec.ts`

**Estimated scope:** Medium
