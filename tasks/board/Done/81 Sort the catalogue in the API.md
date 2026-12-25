# Task 81: Sort the catalogue in the API

**Priority:** HIGH

[tag:phase-4] [tag:backend] [tag:api] [tag:M]

**Issue:** #131

**Description:** `GET /api/records` accepts an order: price and year in both directions, and newest first. It combines with the search, the filters and the pages. Without it, the order stays the one of today.

**Acceptance criteria:**
- [x] Each order returns the records as `docs/api-conventions.md` says, combined with the search and the filters. Without `sort`, the answer is the same as before.
- [x] Walking every page of any order returns every record exactly once, also when many records share the price or the year.
- [x] An unknown value is a 400 with Problem Details. An empty one is the default order, like an empty filter.
- [x] Each rule has a test at the lowest layer that can catch it. An API regression test walks every page of a sorted result.
- [x] `docs/openapi.yaml` is updated on purpose, and the change is not breaking.

**Verification:**
- [x] `./gradlew build` passes, and `apiRegressionTest` passes against the stack.
- [x] `./gradlew :app:pitest` stays at or above its threshold.
- [x] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green. *(The script passes. `pr-gate` runs on the pull request.)*

**Dependencies:** 79

**Parent:** None

**Children:** None

**Files likely touched:**
- `CatalogueService.java`, `RecordController.java`, and a type for the order in `domain`
- Their tests, and `CatalogueApiTest.java`
- `docs/openapi.yaml`, `docs/api-conventions.md`, `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- The order must not depend on the collation of the database (see `CATALOGUE_ORDER`). Price, year and id do not.
- Say in the handoff which layer tests "sorted, filtered and more than one page" together, and why. Card 92 needs to know it. Do not leave out a test to make room for a simulated bug.

## Handoff (2026-12-25, round 1)

**Pull request:** [#137](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/137)

- **What it does:** `GET /api/records` takes `sort` with the five values of section 10. `RecordSort` (domain) has the names, and `CatalogueService.orderOf` says what each one means and ends every order with the `id`, ascending. Without `sort`, the request asks for the same order as before.
- **Tests, at the lowest layer:**
  - Unit, `CatalogueServiceTest`: field, direction and `id` of each order.
  - Slice, `RecordControllerTest`: the five values are read from the address, an empty one is the default, an unknown one is a 400.
  - Slice with PostgreSQL, the new `RecordSortTest`: each order, equal prices and years across pages, and an order with a search, a filter and pages.
  - API regression, `CatalogueApiTest.walkingThePagesOfASortedFilterFindsEveryMatchOnceInOrder`: every page of the Rock LPs by price, high to low.
  - `RecordApiDocsTest`: the published values.
- **Seen failing:** the unit, slice and specification tests before the code. The test of equal prices and years also with the `id` left out: 4 of 4 cases. The API test with the order lost in the controller, and with the `id` reversed. `emptyOrderIsTheDefaultOne` passed from the start, because an unknown parameter was ignored: it was not seen failing.
- **Checks:**
  - `./gradlew build` passes; `:app:test` 388 of 388, 0 skipped.
  - `:app:pitest` 89% (68 of 76). The 8 that remain are in code without a unit test, and every mutant that a test reaches is killed.
  - `apiRegressionTest` 41 of 41 against a stack of this branch (project `t81`, removed). After these runs only comments and documents changed.
  - `openApiCheck` said "NON-BREAKING CHANGE" before the baseline was updated.
- **Documentation:** `docs/api-conventions.md` (sections 5, 6, 7 and 10), `app/README.md`, `docs/openapi.yaml`. `docs/traceability.md` has the 6 scenarios of #131 that the API covers; the page ones come with Task 82.
- **Skills used:**
  - `test-driven-development`: tests written and seen failing before the code, as above.
  - `incremental-implementation`: service, then controller and specification, then the API test.
  - `api-and-interface-design`: an optional parameter, checked where it enters, with the error format that already exists.
  - `source-driven-development`: [PostgreSQL on `LIMIT` and `ORDER BY`](https://www.postgresql.org/docs/18/queries-limit.html), [Spring Data on `Sort`](https://docs.spring.io/spring-data/jpa/reference/repositories/query-methods-details.html), and the source of Spring's converter for the empty value.
  - `story-to-test-cases`: 11 cases, all covered.
  - `write-tests`: the API test.

### For card 92: which layers test "sorted, filtered and more than one page" together

| Layer | Test | Runs on |
|---|---|---|
| Slice, real PostgreSQL | `RecordSortTest.orderCombinesWithTheSearchAFilterAndThePages` | **Every pull request** |
| Unit | `CatalogueServiceTest.chosenOrderReachesTheRepositoryWithTheFilterAndThePage` | **Every pull request** |
| Slice, web | `RecordControllerTest.orderReachesTheServiceWithTheSearchTheFiltersAndThePage` | **Every pull request** |
| API E2E | `CatalogueApiTest.walkingThePagesOfASortedFilterFindsEveryMatchOnceInOrder` | Nightly |

The database sorts, filters and cuts the pages in one query, so the slice is the lowest layer that can catch a wrong combination. **The bug planned in card 92 would probably be caught on the pull request, not only by the nightly.** Then the bug has to change, not the tests ([rule 2](../../../docs/simulated-bugs.md#rules-for-every-simulated-bug)).

### Remaining issues

- **Spaces around a value:** Spring removes them, so `sort=%20PRICE_ASC` is accepted, and only spaces is a 400. `format` does the same. Section 10 does not mention it. This comes from reading Spring's code; no test fixes it.
- **The API test does not prove that a missing `id` is noticed:** PostgreSQL returned the two equal prices in the right order by chance. `RecordSortTest` proves it.
- `README.md` still says 45 scenarios. They are the ones of v1, and Task 96 updates the README.
- Task 83 changes the same three documents. The second one to merge updates its branch and generates `docs/openapi.yaml` again.

## Review (2026-12-25): APPROVED

No blocking findings. Checked again by the reviewer:

- `apiRegressionTest`: 41 of 41, 0 skipped, against a stack of this branch (project `r81`, removed).
- Two orders broken on purpose: `PRICE_DESC` without the `id`, and `NEWEST` by release year. Each one failed in `RecordSortTest` and in `CatalogueServiceTest`, 4 of 43 in all.
- **Correction to "Remaining issues":** with only spaces, `sort=%20` answers 200 with the default order, not 400. `sort=%20PRICE_ASC` is accepted, as the handoff says. Both are harmless and need no change.
