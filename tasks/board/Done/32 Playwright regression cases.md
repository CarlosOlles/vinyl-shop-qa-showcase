# Task 32: Playwright regression cases

**Priority:** MEDIUM

[tag:phase-1] [tag:e2e] [tag:M]

**Description:** The `@regression` UI cases that genuinely need a browser. Variants of a rule that is already tested lower down are not repeated here: the UI keeps one representative case to prove the wiring, and the variants stay in the integration and unit tests (lowest layer first).

**Acceptance criteria:**
- [x] Cases:
  - Search without accents finds the accented record (`camaron` → `Camarón`). This is the only search case: case, extra spaces, special characters, empty search and no results are covered by Task 20.
  - Combined filters that return nothing show the empty state.
  - Year range bounds: the form sends both bounds and the records on each bound are shown (inclusive).
  - Adding a record that is already in the cart shows one line with the quantity increased.
  - The cart persists after a reload and when moving between pages.
  - Back keeps the filters: filter the catalogue, leave the page and go back **with a page reload** (not a back/forward cache restore); the selects still show the applied values and the next Apply keeps them. It is the only automated guard for the bug found in the review of Task 26, because Vitest has no DOM there.
  - Back after a cart change shows the current cart: open the cart, follow a line to its record, add it again and go back **with a page reload** (not a back/forward cache restore); the quantity, the total and the header count are the new ones. Same check for the header count on the catalogue. It is the browser side of Task 45; the header that fixes it (`Cache-Control: no-store`) is tested in `CartControllerTest`.
  - "Try again": when the API request fails, the catalogue shows its error state, and the button loads the records once the API answers (found in the reviews of Tasks 25 and 31).
  - Issue #8, "Catalogue page in the browser keeps the page on reload": go to page 2, the address shows page 2, and a reload shows the same records.
  - Issue #9, "Detail page reached from the catalogue" and "Deep link and reload": open a record from the catalogue; open it directly by its address, reload, same record.
- [x] Each test has a comment naming the edge case and the acceptance criterion (issue from Task 39) it comes from, and, for the search case, where the other variants are tested.
- [x] Tests are independent and run in parallel.

**Verification:**
- [x] With the Compose stack up: `npx playwright test --grep @regression` passes three times in a row with no flaky results.

**Dependencies:** 31

**Parent:** None

**Children:** None

**Files likely touched:**
- `e2e/tests/search.spec.ts`
- `e2e/tests/filters.spec.ts`
- `e2e/tests/cart.spec.ts`

**Estimated scope:** Medium

## Handoff (round 1, backlog-worker)

**Summary:** ten new `@regression` tests in four files: the eight cases of this card (the Back-to-cart case is two tests, cart page and catalogue header) and one leftover from Task 27. With `seeded-cart.spec.ts`, the suite has 11 `@regression` tests and one `@smoke`.

**Files changed:** new `e2e/tests/search.spec.ts`, `filters.spec.ts`, `cart.spec.ts`, `try-again.spec.ts`; `e2e/fixtures/index.ts` (`goBackWithReload`); `e2e/pages/catalogue-page.ts` (`label`, `style`, `format`, `tryAgain`); `e2e/pages/cart-page.ts` (`status`); `e2e/README.md`; this card.

**Tests** (own Compose stack `vinyl-shop-32`, port 8132, removed afterwards):
- `npx playwright test --grep @regression`: 11 of 11, three times in a row, no retries (none locally).
- `npx playwright test --repeat-each=15 --workers=8`: 180 of 180.
- `npm run typecheck` and `npm run lint`: clean.
- `./gradlew build` was not run: nothing in the Gradle modules or the frontend changed. The PR pipeline runs it.

**Proof that the tests fail** (throwaway copies outside the repository, built under their own image tags; nothing committed):

| Removed or broken | Test that fails |
|---|---|
| `autocomplete="off"` on the selects (`filters.ts`) | Back keeps the filters: Label is "" instead of "Columbia". 10 of 10 runs |
| `Cache-Control: no-store` (`CartNoStoreFilter`) | Both Back-to-cart tests: quantity 1 instead of 2, "Cart (1)" instead of "Cart (2)". 20 of 20 runs |
| The reload in the "Try again" handler | Try again |
| The check that keeps an earlier error (`cart.ts`) | Error of a failed change |
| Storing the cart id | Cart survives a reload (and the golden path) |
| Upper year bound exclusive | Year range |

The search, empty state and "already in the cart" tests were not tried against a broken build.

**Back really reloads:** `goBackWithReload` fails unless the navigation type is `back_forward`. Playwright starts Chromium with `--disable-back-forward-cache` (seen in its 1.66.1 source, not documented), so Back always reloads here.

**Leftovers from Tasks 26 and 27:**
- Overlapping cart errors: **added**. It was a real defect found in review, and no other layer can load that code.
- Message when the facets fail: **not added**. It is a fixed string in a `catch`, and the reviewer of Task 26 found no test necessary. If it broke, the search and the years would still work.

**Skills used:**
- test-driven-development: the specs were written first and failed (missing page object members and fixture); then the broken builds above.
- incremental-implementation: specs, then page objects and fixture, then the broken builds, then docs.
- source-driven-development: `page.route` (`times`, "Enabling routing disables http cache"), `unroute` and `goBack` checked in Playwright's docs and its 1.66.1 types; navigation types on MDN.

Considered and not invoked: debugging-and-error-recovery (no unexpected failure).

**Decisions:**
- The Back tests do not use `page.route`: it switches the browser's cache off and would hide the bug of Task 45.
- "Back keeps the filters" changes all three selects before leaving. Without a change the browser restores the same value and the bug does not show.
- The failures in "Try again" and in the overlap test are simulated with `route.abort()`: the running shop cannot fail on demand.

**Documentation:** `e2e/README.md` (new fixture, when to mock). `CLAUDE.md` needs no change: no new command.

**Remaining issues:**
- The two scenarios of issues #8 and #9 that were missing here are added in the continuation below.
- "Try again" is tested on the catalogue only, as the card asks. The record and cart pages have their own button code, still without a test.
- Nothing checks that every test has a tag (optional note from the review of Task 31), left for Task 34.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/58

## Handoff (round 1, continued)

**Why:** the orchestrator decided that every case the user stories assign to Task 32 belongs in this PR. `main` (`d167dca`) is merged into the branch.

**The "Task 32" line of each user story, and the test that covers it:**

| Issue | Case | Test |
|---|---|---|
| #8 | Reload keeps the page | **New:** "reloading page 2 of the catalogue shows the same records" (`navigation.spec.ts`) |
| #9 | Catalogue to detail, deep link and reload | **New:** "a record opens from the catalogue and from its own address, and survives a reload" (`navigation.spec.ts`) |
| #10 | Filter and reload | No new test: "going back keeps the filters in the form and in the next Apply" loads the filtered address again. It now also checks the address and the results after Back, which it did not before |
| #11 | `camaron` finds `Camarón` | The search test. It did not check "the address contains the search term, so reloading keeps the result"; now it does |
| #12 | Reload and navigation keep the cart | "the cart survives a reload and moving between pages". It uses one record; several records and a changed quantity are in the golden path |

In #10, returning to page 1 when a filter changes has no browser test: the issue assigns that rule to Vitest (`query.test.ts`).

**Files changed:** new `e2e/tests/navigation.spec.ts`; `search.spec.ts`, `filters.spec.ts`; `e2e/pages/catalogue-page.ts` (`pagination`, `nextPage`); `e2e/pages/record-page.ts` (`content`, `fields`); this card.

**Tests** (own stack, rebuilt after the merge, removed afterwards). There are now 13 `@regression` tests and one `@smoke`:
- `npx playwright test --grep @regression`: 13 of 13, three times in a row.
- `npx playwright test --repeat-each=15 --workers=8`: 210 of 210.
- `npm run typecheck` and `npm run lint`: clean.
- With a build that forgets the query string on a reload, the two new tests and the search test fail; the other 11 pass.
- "Back keeps the filters", changed here, still fails 10 of 10 without `autocomplete="off"`.

**Skills used** (same run, still loaded): test-driven-development (the new spec failed first on missing page object members, then on the broken build), incremental-implementation, source-driven-development.

## Review (round 1): APPROVED

Reviewed at `de4ed4a`, which contains `main` up to `d167dca`. No blocking findings.

**Tests run by the reviewer** (own stack `vinyl-shop-32`, app image rebuilt first):
- `npx playwright test --grep @regression --repeat-each=3`: 39 of 39.
- `npx playwright test`: 14 of 14 (13 `@regression`, one `@smoke`).
- `npm run typecheck` and `npm run lint`: clean.
- `pr-gate` was green on `de4ed4a`. It does not run these tests yet (Task 35).

**Broken builds** (two throwaway images, every test repeated three times; each listed test failed 3 of 3):

| Broken | Tests that fail |
|---|---|
| `autocomplete="off"` removed | Back keeps the filters: Label "" instead of "Columbia" |
| `Cache-Control: no-store` removed | Both Back-to-cart tests: quantity 1 instead of 2, "Cart (1)" instead of "Cart (2)" |
| Reload removed from "Try again" | Try again |
| Check that keeps an earlier error removed | Error of a failed change |
| The form does not send the style | Combined filters |
| `unaccent` removed from the search | Search without accents |
| Every add starts a new cart | Already in the cart |

The last three are the tests the handoff said had not been tried against a broken build.

**Back really reloads:** in the suite's browser, Back gives the type `back_forward` and a new page. In full Chromium with the back/forward cache switched on, the page came back from memory with the type `navigate`, so the check in `goBackWithReload` tells the two apart. In that browser `page.goBack()` itself timed out first; the test would fail there too, only with a different message.

**Coverage:** the table matches the Task 32 lines of issues #8 to #12. Page 1 after a filter change stays in Vitest, as issue #10 says.

**Lower layers:** no case repeats variants. The search and year cases keep one example each, as the card asks. The overlap and "Try again" cases are DOM code that no Vitest test loads.

**Library use:** `page.route` switching the HTTP cache off, and its `times` option, confirmed in Playwright's documentation. `--disable-back-forward-cache` confirmed in the installed 1.66.1.

**Scope, documentation, security:** only `e2e/**` and this card changed; `e2e/README.md` describes the new fixture and the mocking rule correctly; no secrets. The worker's skill record is complete and backed by evidence.

**FYI, no action here:** "Try again" on the record and cart pages has no test, as the handoff says.

**Skills used by the reviewer:** code-review-and-quality, test-driven-development, source-driven-development.
