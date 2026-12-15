# Task 39: v1 user stories as GitHub issues

**Priority:** HIGH

[tag:phase-0] [tag:human] [tag:product] [tag:M]

**Description:** Every feature starts as a user story with Gherkin acceptance criteria (plan, section 3), but the v1 stories do not exist yet. Write them as GitHub issues from the user story template, so the feature tasks, the tests (comments cite "the acceptance criterion in issue #n") and the traceability matrix (Task 38) all point to one source. Creating issues on the public repo is outward-facing: the owner reviews the drafts before they are created.

**Acceptance criteria:**
- [x] One issue per v1 feature, from the user story template (Task 11): catalogue with pagination, record detail, combinable filters (with the filter options from the facets endpoint), free-text search, cart.
- [x] Gherkin scenarios cover the agreed behaviour and its edge cases: default and maximum page size, invalid page/size → error; missing record → not found; year range inclusive on both bounds, `yearFrom > yearTo` → error, filters combined with no results; search ignores case, accents and extra spaces, special characters (`AC/DC`, `'`, `%`) are matched literally, **an empty or blank search returns the whole catalogue** (D9), no results → empty state; adding a record already in the cart increments its quantity, quantity ≥ 1, total = Σ price × quantity, the cart survives a reload. Stock is not checked in v1 (v2).
- [x] Each issue has the "test layers" field filled in (proposed lowest layer per scenario), the labels `user-story` and `v1`, and is added to the GitHub Projects board.
- [x] Feature cards 16–27 get an `**Issue:** #n` line under their priority, and this index's task list stays unchanged.
- [x] The owner approves the drafts before they are created.

**Verification:**
- [x] `gh issue list --label user-story --label v1` lists five issues.
- [x] Manual check: every scenario in the issues maps to at least one task's acceptance criteria.

**Dependencies:** 11, 14a

**Parent:** None

**Children:** None

**Files likely touched:**
- GitHub issues and Projects board
- `tasks/board/TODO/16 …` to `27 …` (the `**Issue:**` line only)

**Estimated scope:** Medium


---

## Owner question (round 1, 2026-12-15): approve the five issue drafts

**Status:** answered. **Owner answer (2026-12-15):** drafts approved as written, with every proposed default: page size default 20, maximum 100, sizes above the maximum capped (not rejected); labels `user-story` + `v1` + `enhancement`; items on private board #1 with Status `Backlog`. Issues created as #8-#12 (see Handoff, round 2).

**Context.** The five drafts are below, written in the shape the user story form (Task 11) produces: user story, Gherkin acceptance criteria, test layers, why these layers (one line per scenario group naming the task whose acceptance criteria cover it), notes. The labels `user-story` and `v1` do not exist yet, so they are created first. Issue numbers are assigned by GitHub at creation (open PRs from other tasks share the number sequence), so the `**Issue:** #n` lines on cards 16-27 are written only after creation.

**Decisions needed:**

1. **Approve the drafts** as written, or with changes.
2. **Default and maximum page size.** Nothing fixes them yet (Task 15 writes `docs/api-conventions.md`). The drafts propose **default 20, maximum 100**, and follow Task 17 ("default and cap"): a size above the maximum is **capped**, not rejected; size 0, negative or non-numeric and a negative or non-numeric page → 400. Alternative: size above the maximum → 400. Recommendation: cap, because it matches Task 17's unit test and is friendlier to clients.
3. **Labels:** issues get `user-story`, `v1` and also `enhancement` (the form adds it by default). Recommendation: keep `enhancement` so issues created by hand and these ones look the same.
4. **Projects board:** items are added to board #1 with Status `Backlog`. The board stays private (owner decision); only the issues are public.

**Consequences.** Once approved, a worker (or the owner) runs the commands below, then adds the `**Issue:**` lines to cards 16-27 in this same PR and records the issue URLs here. Mapping of cards to issues:

| Card | Issue(s) |
| --- | --- |
| 16 Catalogue data model and seed data | catalogue (seed data also backs filters and search) |
| 17 Catalogue list endpoint | catalogue |
| 18 Record detail endpoint | record detail |
| 19 Combinable filters | filters |
| 20 Accent- and case-insensitive search | search |
| 21 Cart domain and persistence | cart |
| 22 Cart API endpoints | cart |
| 23 OpenAPI baseline | all five |
| 24 Frontend catalogue page | catalogue |
| 25 Frontend record detail page | record detail |
| 26 Frontend filters and search | filters, search |
| 27 Frontend cart | cart |

Card 16 gets the catalogue issue first, then filters and search (`**Issue:** #8, #10, #11`) because its seed data is specified by their backgrounds.

### Exact commands (Git Bash, run from the folder holding the five body files)

Each body file is the content of the matching draft below, between the `~~~~markdown` fences.

```bash
REPO=CarlosOlles/vinyl-shop-qa-showcase
gh label create user-story --repo "$REPO" --color C2E0C6 --description "Product user story with Gherkin acceptance criteria"
gh label create v1 --repo "$REPO" --color FEF2C0 --description "Scope of v1 (plan, section 3)"

create() {  # $1 title, $2 body file; prints the issue URL and adds it to board #1 in Backlog
  url=$(gh issue create --repo "$REPO" --title "$1" --body-file "$2" \
        --label user-story --label v1 --label enhancement)
  echo "$url"
  item=$(gh project item-add 1 --owner CarlosOlles --url "$url" --format json --jq .id)
  gh project item-edit --project-id PVT_kwHOAG7RKc4Bv8aS --id "$item" \
     --field-id PVTSSF_lAHOAG7RKc4Bv8aSzht6q9A --single-select-option-id 267b7120
}
create "[Story]: Catalogue with pagination"            1-catalogue.md
create "[Story]: Record detail"                        2-detail.md
create "[Story]: Combinable catalogue filters"         3-filters.md
create "[Story]: Accent- and case-insensitive search"  4-search.md
create "[Story]: Cart"                                 5-cart.md

gh issue list --repo "$REPO" --label user-story --label v1   # verification: five issues
```

(`267b7120` is the `Backlog` option of the board's Status field; IDs read with `gh project field-list 1 --owner CarlosOlles --format json` on 2026-12-15.)

### Draft 1: [Story]: Catalogue with pagination (`1-catalogue.md`)

~~~~markdown
### User story

As a record collector browsing the shop,
I want to page through the whole catalogue,
so that I can see every record without loading everything at once.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Catalogue with pagination

  Background:
    Given the catalogue holds the seed records
    # Proposed values, to be fixed in docs/api-conventions.md (Task 15):
    # default page size 20, maximum page size 100. The API's page is zero-based.

  Scenario: First page with the default page size
    When I request the catalogue without page or size
    Then I get page 0 with 20 records
    And the response states the page, the size, the total number of records and the total number of pages

  Scenario: Requested page and size
    When I request page 1 with size 5
    Then I get 5 records
    And none of them appears on page 0 with size 5

  Scenario: Pages cover the whole catalogue without overlap
    When I walk every page with size 5
    Then every record appears exactly once

  Scenario: Size above the maximum is capped
    When I request size 1000
    Then I get at most 100 records
    And the response states size 100

  Scenario: Page past the last one
    When I request a page number beyond the total number of pages
    Then I get an empty page
    And the totals still describe the whole catalogue

  Scenario Outline: Invalid page or size is rejected
    When I request page "<page>" with size "<size>"
    Then I get a 400 error in the common error format
    Examples:
      | page | size |
      | -1   | 20   |
      | abc  | 20   |
      | 0    | 0    |
      | 0    | -5   |
      | 0    | abc  |

  Scenario: Catalogue page in the browser keeps the page on reload
    Given I am on the catalogue page
    When I go to page 2
    Then the address shows page 2 (one-based for people)
    And reloading the page shows the same records

  Scenario: Catalogue page shows an error state when the API fails
    Given the API answers with an error
    When I open the catalogue page
    Then I see an error message instead of the record list
```

### Test layers

- [x] Unit (JUnit 5, Mockito, AssertJ / Vitest)
- [x] Integration slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers)
- [x] Service integration (`@SpringBootTest` + Testcontainers)
- [x] Contract (Pact consumer/provider, OpenAPI schema)
- [x] API E2E (REST Assured)
- [x] UI E2E (Playwright)

### Why these layers

- Default page size, cap at the maximum, mapping to DTOs: unit test of the service with the repository mocked (Task 17, `CatalogueServiceTest`).
- Invalid page or size → 400: `@WebMvcTest`, service mocked (Tasks 15, 17).
- Pages do not overlap and cover the catalogue; page past the last one: `@SpringBootTest` + Testcontainers over the seed data (Tasks 16, 17).
- Envelope shape for the frontend: Pact consumer/provider and the OpenAPI baseline (Tasks 23, 28, 29).
- One request against the deployed stack: API E2E (Task 30).
- One-based page in the address, error state: Vitest on the page-number mapping and rendering (Task 24).
- Reload keeps the page: one Playwright case, because only a real browser proves URL, reload and rendering together (Task 32).

### Notes

- Sorting is out of scope (v2).
- The default and maximum page size are proposals until `docs/api-conventions.md` (Task 15) fixes them; the scenarios follow that document.
- Tasks: 15, 16, 17, 23, 24.
~~~~

### Draft 2: [Story]: Record detail (`2-detail.md`)

~~~~markdown
### User story

As a record collector,
I want to open one record and see all its details,
so that I can decide whether to buy it.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Record detail

  Scenario: Detail of an existing record
    Given a record exists in the catalogue
    When I request it by its id
    Then I get its artist, title, year, label, style, format, price and stock
    And the price is a decimal string with two decimals

  Scenario: Missing record
    When I request a record id that does not exist
    Then I get a 404 error in the common error format

  Scenario: Malformed record id
    When I request the record id "abc"
    Then I get a 400 error in the common error format

  Scenario: Detail page reached from the catalogue
    Given I am on the catalogue page
    When I open a record
    Then I see every field of that record and its formatted price

  Scenario: Deep link and reload
    When I open the detail page of a record directly by its address
    And I reload it
    Then I still see that record

  Scenario: Friendly message for a missing record
    When I open the detail page of a record id that does not exist
    Then I see a "record not found" message

  Scenario: Missing or malformed id in the address
    When I open the detail page without an id, or with the id "abc"
    Then I see a "record not found" message
    And no request is sent to the API
```

### Test layers

- [x] Unit (JUnit 5, Mockito, AssertJ / Vitest)
- [x] Integration slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers)
- [ ] Service integration (`@SpringBootTest` + Testcontainers)
- [x] Contract (Pact consumer/provider, OpenAPI schema)
- [x] API E2E (REST Assured)
- [x] UI E2E (Playwright)

### Why these layers

- 200 with every field, 404 and 400: `@WebMvcTest` with the service mocked (Task 18).
- Fields and formats the frontend relies on, and the 404 shape: Pact consumer/provider and the OpenAPI baseline (Tasks 23, 28, 29).
- Detail of a seed record against the deployed stack: API E2E (Task 30).
- Rendering, formatted price and both not-found states (including "no API call"): Vitest with the API client mocked (Task 25).
- Catalogue → detail navigation and deep link + reload: one Playwright case, as it needs real navigation (Task 32).

### Notes

- The "Add to cart" button on this page belongs to the cart story.
- Tasks: 18, 23, 25.
~~~~

### Draft 3: [Story]: Combinable catalogue filters (`3-filters.md`)

~~~~markdown
### User story

As a record collector looking for something specific,
I want to filter the catalogue by year range, label, style and format, choosing from the values that exist,
so that I only see the records that interest me.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Combinable catalogue filters

  Scenario: Year range includes both bounds
    Given records from 1969, 1970, 1975, 1980 and 1981
    When I filter from 1970 to 1980
    Then I get the records from 1970, 1975 and 1980
    And not the ones from 1969 or 1981

  Scenario: Only one year bound
    When I filter with only "yearFrom" 1980
    Then I get every record from 1980 onwards
    When I filter with only "yearTo" 1970
    Then I get every record up to 1970

  Scenario: Same year on both bounds
    When I filter from 1975 to 1975
    Then I get only the records from 1975

  Scenario: Year range in the wrong order
    When I filter from 1990 to 1980
    Then I get a 400 error in the common error format

  Scenario: Unknown format
    When I filter by format "8-track"
    Then I get a 400 error in the common error format

  Scenario Outline: Single filter
    When I filter by <filter> "<value>"
    Then every record returned has <filter> "<value>"
    Examples:
      | filter | value     |
      | label  | Blue Note |
      | style  | Jazz      |
      | format | LP        |

  Scenario: Filters are combined with AND
    When I filter by label, style, format and year range together
    Then every record returned matches all of them

  Scenario: Combined filters with no results
    When I combine filters that no record matches
    Then I get an empty page with 0 records in total, not an error
    And the catalogue page shows an empty-state message

  Scenario: Filters work with pagination
    Given a filter that matches more records than one page
    When I walk every page of the filtered result
    Then every matching record appears exactly once

  Scenario: Filter options come from the catalogue
    When I request the facets
    Then I get the distinct labels, styles and formats, each sorted
    And the minimum and maximum year of the catalogue
    And the filter controls on the catalogue page offer exactly those values

  Scenario: Filters in the address survive a reload
    Given I filtered the catalogue page by style "Jazz" and went to page 2
    When I change the label filter
    Then I am back on page 1
    And the address reflects every active filter
    And reloading the page restores the same filters and results

  Scenario: Invalid year range in the browser
    When I enter a "from" year later than the "to" year
    Then I see a validation message and the results do not change
```

### Test layers

- [x] Unit (JUnit 5, Mockito, AssertJ / Vitest)
- [x] Integration slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers)
- [ ] Service integration (`@SpringBootTest` + Testcontainers)
- [x] Contract (Pact consumer/provider, OpenAPI schema)
- [x] API E2E (REST Assured)
- [x] UI E2E (Playwright)

### Why these layers

- Each filter, AND combinations, both year bounds, single bound, empty results, filtered pagination and the facets query: `@DataJpaTest` with Testcontainers PostgreSQL, because the queries are the risk (Task 19).
- `yearFrom > yearTo`, unknown format → 400 and the facets response shape: `@WebMvcTest` (Task 19); service changes: unit tests in `CatalogueServiceTest` (Task 19).
- Invalid filters (400) and facets as the frontend uses them: Pact and the OpenAPI baseline (Tasks 23, 28, 29).
- Combined filters on the deployed stack: API E2E (Task 30).
- Query string ↔ filter state, reset to page 1, validation message, options from facets: Vitest (Task 26).
- One Playwright case for filter + reload, the wiring a unit test cannot prove (Task 32).

### Notes

- The example values (`Blue Note`, `Jazz`, `LP`, the years) stand for values in the seed data (Task 16); tests use the real seed values.
- Sorting is out of scope (v2).
- Tasks: 16, 19, 23, 26.
~~~~

### Draft 4: [Story]: Accent- and case-insensitive search (`4-search.md`)

~~~~markdown
### User story

As a record collector,
I want to search the catalogue by artist or title without worrying about accents, capitals or stray spaces,
so that I find a record however I type its name.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Free-text search

  Background:
    Given the catalogue holds "Camarón" and "Peña" records, an "AC/DC" record
    And a title with an apostrophe and a title with a "%" sign

  Scenario: Search matches artist and title
    When I search for a word that appears only in one record's title
    Then I get that record
    When I search for a word that appears only in one record's artist
    Then I get that record

  Scenario Outline: Search ignores case and accents
    When I search for "<term>"
    Then I get the "<expected>" records
    Examples:
      | term     | expected |
      | camaron  | Camarón  |
      | CAMARÓN  | Camarón  |
      | pena     | Peña     |

  Scenario: Search ignores extra spaces
    When I search for "   camaron   " or for the artist's words separated by several spaces
    Then I get the same records as with single spaces and no padding

  Scenario Outline: Special characters are matched literally
    When I search for "<term>"
    Then I only get records whose artist or title contains "<term>"
    Examples:
      | term  |
      | AC/DC |
      | '     |
      | %     |
      | _     |

  Scenario: Empty or blank search returns the whole catalogue (D9)
    When I search for "" or for "   "
    Then I get the whole catalogue, paginated as without a search
    And any active filters still apply

  Scenario: Search combined with filters and pagination
    When I search for a term and filter by a year range
    Then I only get records that match both, paginated

  Scenario: No results
    When I search for a term no record contains
    Then I get an empty page with 0 records in total, not an error
    And the catalogue page shows an empty-state message

  Scenario: Search in the browser
    Given I am on the catalogue page
    When I search for "camaron"
    Then I see the "Camarón" records
    And the address contains the search term, so reloading keeps the result
```

### Test layers

- [x] Unit (JUnit 5, Mockito, AssertJ / Vitest)
- [x] Integration slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers)
- [ ] Service integration (`@SpringBootTest` + Testcontainers)
- [x] Contract (Pact consumer/provider, OpenAPI schema)
- [x] API E2E (REST Assured)
- [x] UI E2E (Playwright)

### Why these layers

- Trim, collapse spaces, escape `%` and `_`, blank → no search term: unit tests of the search-term normaliser (Task 20).
- Case, accents (`unaccent`), artist and title, special characters, no results, empty and blank query, search + filters + pagination: repository integration tests on real PostgreSQL, because `unaccent` does not exist in an in-memory database (Task 20, ADR 0001).
- The `q` parameter in the API contract: OpenAPI baseline and Pact (Tasks 23, 28, 29).
- One accent-insensitive search against the deployed stack: API E2E (Task 30).
- Search term ↔ query string, empty search shows the whole catalogue: Vitest (Task 26).
- One representative browser case (`camaron` finds `Camarón`) to prove the wiring; the other variants stay at lower layers (plan, section on UI E2E; Task 32).

### Notes

- Search covers artist and title only.
- The background names data the seed migration must contain (Task 16).
- Tasks: 16, 20, 23, 26.
~~~~

### Draft 5: [Story]: Cart (`5-cart.md`)

~~~~markdown
### User story

As a shopper without an account,
I want to put records in a cart, change quantities and see the total,
so that I know what I am going to buy and how much it costs.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Cart

  Scenario: First add creates the cart
    Given I have no cart
    When I add a record
    Then a cart is created with one line, quantity 1
    And the total equals the record's price

  Scenario: Adding a record already in the cart increments its quantity
    Given my cart holds a record with quantity 1
    When I add the same record again
    Then the cart still has one line for it, now with quantity 2

  Scenario: Total is the sum of price times quantity
    Given my cart holds a record at 19.99 with quantity 3 and a record at 24.50 with quantity 1
    Then the total is 84.47
    And prices and the total are decimal strings with two decimals

  Scenario: Change the quantity
    Given my cart holds a record with quantity 1
    When I set its quantity to 4
    Then the line has quantity 4 and the total is updated

  Scenario Outline: Quantity must be at least 1
    When I set a line's quantity to <quantity>
    Then I get a 400 error in the common error format
    And the cart is unchanged
    Examples:
      | quantity |
      | 0        |
      | -1       |

  Scenario: Remove a line
    Given my cart holds two records
    When I remove one of them
    Then only the other one is left and the total is recalculated

  Scenario: Empty cart
    Given my cart has no lines
    Then its total is 0.00

  Scenario Outline: Unknown or malformed identifiers
    When I use <case>
    Then I get a <status> error in the common error format
    Examples:
      | case                                 | status |
      | a cart id that does not exist        | 404    |
      | a record id that does not exist      | 404    |
      | a cart id that is not a UUID         | 400    |

  Scenario: Cart survives a reload and navigation
    Given I added two records and changed one quantity
    When I reload the page and move between the catalogue, a record and the cart
    Then I see the same cart, lines and total
    And the header shows the number of items in the cart on every page

  Scenario: A stored cart that no longer exists starts a new cart
    Given my browser stores a cart id the API does not know
    When I add a record
    Then a new cart is created and used from then on
```

### Test layers

- [x] Unit (JUnit 5, Mockito, AssertJ / Vitest)
- [x] Integration slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers)
- [x] Service integration (`@SpringBootTest` + Testcontainers)
- [x] Contract (Pact consumer/provider, OpenAPI schema)
- [x] API E2E (REST Assured)
- [x] UI E2E (Playwright)

### Why these layers

- Increment instead of a new line, quantity ≥ 1, total with `BigDecimal` and HALF_EVEN, empty cart: domain unit tests written first (Task 21).
- Cart and lines persisted: `@DataJpaTest` with Testcontainers (Task 21).
- 404 for unknown cart or record, 400 for a malformed id or quantity < 1: `@WebMvcTest` per endpoint and `CartServiceTest` (Task 22).
- Add → change quantity → remove → total through the real stack: service integration test (Task 22).
- Add, remove, change quantity as the frontend uses them: Pact and the OpenAPI baseline (Tasks 23, 28, 29).
- Cart flow on the deployed stack: API E2E (Task 30).
- Cart id in localStorage, lazy creation, unknown stored id → new cart, header count: Vitest on the cart store (Task 27).
- Reload and navigation keep the cart: one Playwright case, because only a browser proves localStorage + reload + pages together (Task 32).

### Notes

- Stock is not checked in v1: adding a record with stock 0 is not rejected. Stock control is v2.
- The cart is anonymous and server-side, identified by a random UUID generated by the server.
- Tasks: 21, 22, 23, 25, 27.
~~~~

---

## Handoff (round 1)

**Result:** NEEDS-OWNER (drafts ready; nothing created on GitHub).

**Implementation summary.** Wrote the five v1 user stories as issue-form bodies with Gherkin scenarios covering every edge case listed in the acceptance criteria (default/maximum page size, invalid page/size, missing and malformed record id, inclusive year bounds, `yearFrom > yearTo`, combined filters with no results, facets, case/accents/extra spaces, `AC/DC`/`'`/`%`/`_` literal, empty or blank search → whole catalogue (D9), no results, cart increment, quantity ≥ 1, total = Σ price × quantity, reload survival; stock not checked in v1). Each draft fills the test-layers field and maps every scenario group to the task whose acceptance criteria cover it (manual verification check). Prepared the exact `gh` commands for labels, issues and the private Projects board. Fixed the README's link to the private Projects board (it 404s for the public): the README now links the public `user-story` issue list and states that the board is private.

**Files changed:** `README.md`; this card (moved `TODO` → `In Progress`). Cards 16-27 unchanged until the issue numbers exist.

**Tests:** no build or test command applies (no code). Verification `gh issue list --label user-story --label v1` cannot pass until the issues are created. Read-only checks run: `gh label list` (labels `user-story`, `v1` missing), `gh project list` / `field-list` (board #1, Status options).

**Skills used:** none beyond the worker definition (product writing; no code).

**Documentation:** README board paragraph updated. `docs/ai-assisted-development.md` needs no change: the workflow is unchanged.

**Remaining:** owner approval → run the commands → add `**Issue:**` lines to cards 16-27 → move to To Review.

## Handoff (round 2, 2026-12-15)

**Result:** ready for review.

**Owner answer recorded** (relayed by the orchestrator and recorded in the ledger on 2026-12-15): drafts approved as written; default page size 20, maximum 100, sizes above the maximum capped (not rejected); labels `user-story` + `v1` + `enhancement`; issues added to private board #1 with Status `Backlog`.

**Done on GitHub** with the commands above, run unchanged from the five body files:
- Labels created: `user-story` (#C2E0C6), `v1` (#FEF2C0).
- Issues: [#8 Catalogue with pagination](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/8), [#9 Record detail](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/9), [#10 Combinable catalogue filters](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/10), [#11 Accent- and case-insensitive search](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/11), [#12 Cart](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/12); each labelled `enhancement, user-story, v1`.
- Board #1: all five items added, Status `Backlog` (checked with `gh project item-list 1 --owner CarlosOlles`).

**Files changed:** `README.md` (board paragraph: links the public `user-story` issue list, states the board is private); cards 16-27 (`**Issue:**` line only, per the mapping table: 16 → #8, #10, #11; 17 → #8; 18 → #9; 19 → #10; 20 → #11; 21, 22 → #12; 23 → #8-#12; 24 → #8; 25 → #9; 26 → #10, #11; 27 → #12); this card. `tasks/plan.md` is unchanged.

**Tests / verification:** no build or test command applies (no code). `gh issue list --label user-story --label v1` lists five issues (#8-#12). Manual check: every scenario group in each issue's "Why these layers" names the task whose acceptance criteria cover it (Tasks 15-30, 32); the scenarios were checked against cards 15-27 while drafting.

**Skills used:** none beyond the worker definition (product writing; no code).

**Decisions:** issue numbers were taken from GitHub at creation, not predicted. Card 23 links all five issues because its baseline covers every v1 endpoint.

**Documentation:** README updated. `docs/ai-assisted-development.md` unchanged: the workflow did not change.

**Remaining issues:** `docs/api-conventions.md` (Task 15) must record default 20 / maximum 100 / capped, which issue #8 states as the owner's decision.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/13 (branch `chore/39-user-story-issues`, rebased on `27caa34`).

## Review (round 1, 2026-12-15)

**Verdict:** APPROVED.

**Checked**
- **Issues match the approved drafts.** The bodies of #8-#12 (`gh issue view --json body`) are byte-identical to Drafts 1-5 on this card (diffed after normalising line endings and trailing blank lines). Titles match the commands. All five are open and labelled `enhancement, user-story, v1`, which is the owner's label decision.
- **Labels.** `user-story` (#C2E0C6) and `v1` (#FEF2C0) exist with the descriptions in the commands.
- **Board.** All five issues are items on board #1 ("Vinyl Shop — product user stories") with Status `Backlog` (`gh issue view --json projectItems`).
- **Verification command.** `gh issue list --label user-story --label v1` lists exactly five issues (#8-#12).
- **Owner decisions are reflected.** Default page size 20, maximum 100, size above the maximum capped (#8). Stock is not checked in v1 (#12 Notes). An empty or blank search returns the whole catalogue (D9, #11).
- **Template shape.** Each body has the five sections of `.github/ISSUE_TEMPLATE/user-story.yml` (User story, Acceptance criteria (Gherkin), Test layers, Why these layers, Notes). The test-layer checkboxes match the layers named in "Why these layers".
- **Edge cases in acceptance criterion 2.** Every listed case has a scenario: default and maximum page size, invalid page/size → 400, missing record → 404, inclusive year bounds, `yearFrom > yearTo` → 400, combined filters with no results, case, accents and extra spaces, `AC/DC`, `'` and `%` matched literally (plus `_`), empty or blank search → whole catalogue, no results → empty state, increment on re-add, quantity ≥ 1, Σ price × quantity, reload survival, and stock not checked. Worked example in #12: 19.99 × 3 + 24.50 = 84.47, which is correct.
- **Scenario → task acceptance criteria.** I mapped each scenario by hand against cards 15-32:
  - #8: Tasks 15, 17 and 24.
  - #9: Tasks 15, 18, 24 and 25.
  - #10: Tasks 19, 24, 26 and 32.
  - #11: Tasks 16, 20, 26 and 32.
  - #12: Tasks 15, 21, 22, 27 and 32.

  Every scenario maps, with the one exception below.
- **Cards 16-27.** Each card gained only the `**Issue:** #n` line under its priority, and the lines follow the mapping table. `tasks/plan.md` is unchanged.
- **Owned paths.** The PR changes only `README.md`, cards 16-27 and this card. `CLAUDE.md` and `CONSTRAINTS.md` are untouched. The change has no secrets.
- **README.** The paragraph no longer links the private board, which would 404 for the public. It now links the public `user-story` issue query, which is correct. `docs/ai-assisted-development.md` needs no change because the workflow did not change. That rationale is valid.

**Findings (none blocking)**
- **Consider (follow-up for Task 17):** #8's scenario "Page past the last one" (empty page, totals still describe the whole catalogue) is not stated in any task's acceptance criteria. Task 17's service integration test walks the pages up to the last one but not beyond it. "Why these layers" assigns the scenario to Tasks 16 and 17. Spring Data's default behaviour makes it very likely to pass anyway. The fix lies outside this task's owned paths (the AC of card 17), and the issue text is owner-approved, so this does not block. Recommendation: the Task 17 worker covers it in the `@SpringBootTest` (or the orchestrator adds it to card 17's acceptance criteria).
- **FYI:** Task 15 must record default 20 / maximum 100 / capped in `docs/api-conventions.md`. The worker already lists this under Remaining issues.

**Tests:** no build or test command applies, because the change is Markdown and GitHub issues only and touches no code. The verification commands above were run by the reviewer.
